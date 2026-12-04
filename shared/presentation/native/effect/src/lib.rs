// 렌더러를 부르는 진입점은 Android·iOS 에만 있다. 호스트에서는 순수 함수 테스트만 돈다.
#![cfg_attr(not(any(target_os = "android", target_os = "ios")), allow(dead_code))]

use std::borrow::Cow;
use std::ffi::c_void;
use raw_window_handle::{RawDisplayHandle, RawWindowHandle};
use wgpu::CurrentSurfaceTexture;

#[cfg(target_os = "android")]
mod android;
#[cfg(target_os = "ios")]
mod ios;

pub const MAX_GLASS: usize = 16;
// 셰이더는 모서리 반지름을 vec4 하나에 넷씩 담는다.
const _: () = assert!(MAX_GLASS % 4 == 0);

/// 판 개수는 셰이더 파일에 적지 않고 여기서 주입한다.
fn shader_source() -> String {
    format!("const MAX_GLASS: u32 = {MAX_GLASS}u;\n{}", include_str!("rain.wgsl"))
}

const UNIFORM_FLOATS: usize = 4 * (3 + MAX_GLASS + MAX_GLASS / 4);

/// 좌표와 길이는 모두 화면 대비 비율이다. 표면 해상도가 바뀌어도 Kotlin 이 다시 보낼 필요가 없다.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Glass {
    pub x: f32,
    pub y: f32,
    pub w: f32,
    pub h: f32,
    /// 화면 높이 대비 모서리 반지름.
    pub radius: f32,
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct View {
    /// 1 이 화면을 꽉 채우는 크기다.
    pub zoom: f32,
    /// 화면 가운데에 올 표지 위의 점(0~1).
    pub center: [f32; 2],
    /// 번인을 피해 화면 전체를 옮기는 양(화면 대비).
    pub shift: [f32; 2],
}

impl Default for View {
    fn default() -> Self {
        Self { zoom: 1.0, center: [0.5, 0.5], shift: [0.0, 0.0] }
    }
}

/// 플랫폼 경계는 판 하나를 x, y, w, h, radius 다섯 값으로 이어 붙인 배열로 넘긴다.
fn glass_from_flat(values: &[f32]) -> Vec<Glass> {
    values
        .chunks_exact(5)
        .take(MAX_GLASS)
        .map(|v| Glass { x: v[0], y: v[1], w: v[2], h: v[3], radius: v[4] })
        .collect()
}

/// 유리 판 아래 흐림의 반경(화면 높이 대비).
const GLASS_BLUR: f32 = 0.04;

fn pack_uniforms(
    resolution: [f32; 2],
    time: f32,
    cover_size: [f32; 2],
    view: &View,
    glass: &[Glass],
) -> [f32; UNIFORM_FLOATS] {
    let count = glass.len().min(MAX_GLASS);
    let mut out = [0f32; UNIFORM_FLOATS];
    out[0..4].copy_from_slice(&[resolution[0], resolution[1], time, count as f32]);
    out[4..8].copy_from_slice(&[cover_size[0], cover_size[1], view.zoom, GLASS_BLUR]);
    out[8..12].copy_from_slice(&[view.center[0], view.center[1], view.shift[0], view.shift[1]]);
    for (i, g) in glass.iter().take(count).enumerate() {
        let base = 12 + i * 4;
        out[base..base + 4].copy_from_slice(&[g.x, g.y, g.w, g.h]);
        out[12 + MAX_GLASS * 4 + i] = g.radius;
    }
    out
}

/// 상자 필터로 한 단계씩 줄인 mip 사슬. 첫 단계가 원본이다.
fn mip_chain(rgba: &[u8], width: u32, height: u32) -> Vec<(u32, u32, Vec<u8>)> {
    let mut levels = vec![(width, height, rgba.to_vec())];
    while let Some((w, h, src)) = levels.last() {
        if *w == 1 && *h == 1 {
            break;
        }
        let (w, h) = (*w, *h);
        let (nw, nh) = ((w / 2).max(1), (h / 2).max(1));
        let mut dst = vec![0u8; (nw * nh * 4) as usize];
        for y in 0..nh {
            for x in 0..nw {
                for c in 0..4 {
                    let mut sum = 0u32;
                    for (dx, dy) in [(0, 0), (1, 0), (0, 1), (1, 1)] {
                        let sx = (x * 2 + dx).min(w - 1);
                        let sy = (y * 2 + dy).min(h - 1);
                        sum += src[((sy * w + sx) * 4 + c) as usize] as u32;
                    }
                    dst[((y * nw + x) * 4 + c) as usize] = ((sum + 2) / 4) as u8;
                }
            }
        }
        levels.push((nw, nh, dst));
    }
    levels
}

struct Renderer {
    #[cfg_attr(not(target_os = "android"), allow(dead_code))]
    window: *mut c_void,
    surface: wgpu::Surface<'static>,
    device: wgpu::Device,
    queue: wgpu::Queue,
    config: wgpu::SurfaceConfiguration,
    pipeline: wgpu::RenderPipeline,
    bind_group: wgpu::BindGroup,
    uniforms: wgpu::Buffer,
    cover_size: [f32; 2],
    view: View,
    glass: Vec<Glass>,
}

impl Renderer {
    #[allow(clippy::too_many_arguments)]
    fn new(
        window: *mut c_void,
        raw_display: RawDisplayHandle,
        raw_window: RawWindowHandle,
        width: u32,
        height: u32,
        cover: &[u8],
        cover_w: u32,
        cover_h: u32,
    ) -> Option<Self> {
        let instance = wgpu::Instance::new(wgpu::InstanceDescriptor::new_without_display_handle());
        let surface = unsafe {
            instance.create_surface_unsafe(wgpu::SurfaceTargetUnsafe::RawHandle {
                raw_display_handle: Some(raw_display),
                raw_window_handle: raw_window,
            })
        }
        .ok()?;

        let adapter = pollster::block_on(instance.request_adapter(&wgpu::RequestAdapterOptions {
            power_preference: wgpu::PowerPreference::LowPower,
            compatible_surface: Some(&surface),
            ..Default::default()
        }))
        .ok()?;
        log::info!("adapter: {:?}", adapter.get_info());

        let (device, queue) = pollster::block_on(adapter.request_device(&wgpu::DeviceDescriptor {
            label: None,
            required_features: wgpu::Features::empty(),
            required_limits: wgpu::Limits::downlevel_defaults().using_resolution(adapter.limits()),
            experimental_features: wgpu::ExperimentalFeatures::disabled(),
            memory_hints: wgpu::MemoryHints::MemoryUsage,
            trace: wgpu::Trace::Off,
        }))
        .ok()?;

        let caps = surface.get_capabilities(&adapter);
        // 셰이더가 감마 공간 값으로 계산하므로 sRGB 변환이 없는 포맷을 고른다.
        let format = caps
            .formats
            .iter()
            .copied()
            .find(|f| !f.is_srgb())
            .or_else(|| caps.formats.first().copied())?;
        let mut config = surface
            .get_default_config(&adapter, width.max(1), height.max(1))?;
        config.format = format;
        config.present_mode = wgpu::PresentMode::Fifo;
        surface.configure(&device, &config);

        let shader = device.create_shader_module(wgpu::ShaderModuleDescriptor {
            label: None,
            source: wgpu::ShaderSource::Wgsl(Cow::Owned(shader_source())),
        });

        let mips = mip_chain(cover, cover_w, cover_h);
        let texture = device.create_texture(&wgpu::TextureDescriptor {
            label: None,
            size: wgpu::Extent3d { width: cover_w, height: cover_h, depth_or_array_layers: 1 },
            mip_level_count: mips.len() as u32,
            sample_count: 1,
            dimension: wgpu::TextureDimension::D2,
            format: wgpu::TextureFormat::Rgba8Unorm,
            usage: wgpu::TextureUsages::TEXTURE_BINDING | wgpu::TextureUsages::COPY_DST,
            view_formats: &[],
        });
        for (level, (w, h, data)) in mips.iter().enumerate() {
            queue.write_texture(
                wgpu::TexelCopyTextureInfo {
                    texture: &texture,
                    mip_level: level as u32,
                    origin: wgpu::Origin3d::ZERO,
                    aspect: wgpu::TextureAspect::All,
                },
                data,
                wgpu::TexelCopyBufferLayout { offset: 0, bytes_per_row: Some(w * 4), rows_per_image: Some(*h) },
                wgpu::Extent3d { width: *w, height: *h, depth_or_array_layers: 1 },
            );
        }
        let view = texture.create_view(&wgpu::TextureViewDescriptor::default());
        let sampler = device.create_sampler(&wgpu::SamplerDescriptor {
            address_mode_u: wgpu::AddressMode::ClampToEdge,
            address_mode_v: wgpu::AddressMode::ClampToEdge,
            mag_filter: wgpu::FilterMode::Linear,
            min_filter: wgpu::FilterMode::Linear,
            mipmap_filter: wgpu::MipmapFilterMode::Linear,
            ..Default::default()
        });
        let uniforms = device.create_buffer(&wgpu::BufferDescriptor {
            label: None,
            size: (UNIFORM_FLOATS * 4) as u64,
            usage: wgpu::BufferUsages::UNIFORM | wgpu::BufferUsages::COPY_DST,
            mapped_at_creation: false,
        });

        let bgl = device.create_bind_group_layout(&wgpu::BindGroupLayoutDescriptor {
            label: None,
            entries: &[
                wgpu::BindGroupLayoutEntry {
                    binding: 0,
                    visibility: wgpu::ShaderStages::FRAGMENT,
                    ty: wgpu::BindingType::Buffer {
                        ty: wgpu::BufferBindingType::Uniform,
                        has_dynamic_offset: false,
                        min_binding_size: None,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 1,
                    visibility: wgpu::ShaderStages::FRAGMENT,
                    ty: wgpu::BindingType::Texture {
                        sample_type: wgpu::TextureSampleType::Float { filterable: true },
                        view_dimension: wgpu::TextureViewDimension::D2,
                        multisampled: false,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 2,
                    visibility: wgpu::ShaderStages::FRAGMENT,
                    ty: wgpu::BindingType::Sampler(wgpu::SamplerBindingType::Filtering),
                    count: None,
                },
            ],
        });
        let bind_group = device.create_bind_group(&wgpu::BindGroupDescriptor {
            label: None,
            layout: &bgl,
            entries: &[
                wgpu::BindGroupEntry { binding: 0, resource: uniforms.as_entire_binding() },
                wgpu::BindGroupEntry { binding: 1, resource: wgpu::BindingResource::TextureView(&view) },
                wgpu::BindGroupEntry { binding: 2, resource: wgpu::BindingResource::Sampler(&sampler) },
            ],
        });
        let layout = device.create_pipeline_layout(&wgpu::PipelineLayoutDescriptor {
            label: None,
            bind_group_layouts: &[Some(&bgl)],
            immediate_size: 0,
        });
        let pipeline = device.create_render_pipeline(&wgpu::RenderPipelineDescriptor {
            label: None,
            layout: Some(&layout),
            vertex: wgpu::VertexState {
                module: &shader,
                entry_point: Some("vs_main"),
                buffers: &[],
                compilation_options: Default::default(),
            },
            fragment: Some(wgpu::FragmentState {
                module: &shader,
                entry_point: Some("fs_main"),
                compilation_options: Default::default(),
                targets: &[Some(format.into())],
            }),
            primitive: wgpu::PrimitiveState::default(),
            depth_stencil: None,
            multisample: wgpu::MultisampleState::default(),
            multiview_mask: None,
            cache: None,
        });

        Some(Self {
            window,
            surface,
            device,
            queue,
            config,
            pipeline,
            bind_group,
            uniforms,
            cover_size: [cover_w as f32, cover_h as f32],
            view: View::default(),
            glass: Vec::new(),
        })
    }

    fn resize(&mut self, width: u32, height: u32) {
        self.config.width = width.max(1);
        self.config.height = height.max(1);
        self.surface.configure(&self.device, &self.config);
    }

    fn set_view(&mut self, view: View) {
        self.view = view;
    }

    fn set_glass(&mut self, glass: &[Glass]) {
        self.glass = glass.iter().take(MAX_GLASS).copied().collect();
    }

    fn render(&mut self, time: f32) {
        let frame = match self.surface.get_current_texture() {
            CurrentSurfaceTexture::Success(frame) => frame,
            CurrentSurfaceTexture::Suboptimal(texture) => {
                drop(texture);
                self.surface.configure(&self.device, &self.config);
                return;
            }
            CurrentSurfaceTexture::Outdated | CurrentSurfaceTexture::Lost => {
                self.surface.configure(&self.device, &self.config);
                return;
            }
            _ => return,
        };

        let values = pack_uniforms(
            [self.config.width as f32, self.config.height as f32],
            time,
            self.cover_size,
            &self.view,
            &self.glass,
        );
        let mut bytes = [0u8; UNIFORM_FLOATS * 4];
        for (i, v) in values.iter().enumerate() {
            bytes[i * 4..i * 4 + 4].copy_from_slice(&v.to_ne_bytes());
        }
        self.queue.write_buffer(&self.uniforms, 0, &bytes);

        let view = frame.texture.create_view(&wgpu::TextureViewDescriptor::default());
        let mut encoder = self
            .device
            .create_command_encoder(&wgpu::CommandEncoderDescriptor { label: None });
        {
            let mut pass = encoder.begin_render_pass(&wgpu::RenderPassDescriptor {
                label: None,
                color_attachments: &[Some(wgpu::RenderPassColorAttachment {
                    view: &view,
                    depth_slice: None,
                    resolve_target: None,
                    ops: wgpu::Operations {
                        load: wgpu::LoadOp::Clear(wgpu::Color::BLACK),
                        store: wgpu::StoreOp::Store,
                    },
                })],
                depth_stencil_attachment: None,
                timestamp_writes: None,
                occlusion_query_set: None,
                multiview_mask: None,
            });
            pass.set_pipeline(&self.pipeline);
            pass.set_bind_group(0, &self.bind_group, &[]);
            pass.draw(0..3, 0..1);
        }
        self.queue.submit(Some(encoder.finish()));
        self.queue.present(frame);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn mip_chain_ends_at_one_pixel_and_averages() {
        let rgba = [0, 0, 0, 255, 255, 255, 255, 255, 0, 0, 0, 255, 255, 255, 255, 255];
        let mips = mip_chain(&rgba, 2, 2);
        assert_eq!(mips.len(), 2);
        assert_eq!((mips[1].0, mips[1].1), (1, 1));
        assert_eq!(mips[1].2, vec![128, 128, 128, 255]);
    }

    #[test]
    fn mip_chain_halves_non_square_until_one() {
        let mips = mip_chain(&vec![0u8; 4 * 2 * 4], 4, 2);
        let sizes: Vec<_> = mips.iter().map(|m| (m.0, m.1)).collect();
        assert_eq!(sizes, vec![(4, 2), (2, 1), (1, 1)]);
    }

    #[test]
    fn shader_parses_and_validates_with_injected_glass_count() {
        let module = naga::front::wgsl::parse_str(&shader_source()).expect("wgsl parse");
        naga::valid::Validator::new(naga::valid::ValidationFlags::all(), naga::valid::Capabilities::empty())
            .validate(&module)
            .expect("wgsl validate");
    }

    #[test]
    fn glass_from_flat_drops_partial_tail() {
        let glass = glass_from_flat(&[0.1, 0.2, 0.3, 0.4, 0.05, 9.0, 9.0]);
        assert_eq!(glass, vec![Glass { x: 0.1, y: 0.2, w: 0.3, h: 0.4, radius: 0.05 }]);
    }

    #[test]
    fn uniforms_keep_shader_layout_and_cap_glass() {
        let glass = vec![Glass { x: 0.1, y: 0.2, w: 0.3, h: 0.4, radius: 0.05 }; MAX_GLASS + 3];
        let view = View { zoom: 1.5, center: [0.4, 0.6], shift: [0.01, -0.01] };
        let u = pack_uniforms([800.0, 400.0], 2.0, [1024.0, 1024.0], &view, &glass);
        assert_eq!(UNIFORM_FLOATS, 92);
        assert_eq!(&u[0..4], &[800.0, 400.0, 2.0, MAX_GLASS as f32]);
        assert_eq!(&u[4..8], &[1024.0, 1024.0, 1.5, GLASS_BLUR]);
        assert_eq!(&u[8..12], &[0.4, 0.6, 0.01, -0.01]);
        assert_eq!(&u[12..16], &[0.1, 0.2, 0.3, 0.4]);
        assert_eq!(u[12 + MAX_GLASS * 4], 0.05);
    }
}
