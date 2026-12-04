// 렌더러를 부르는 진입점은 Android·iOS 에만 있다. 호스트에서는 순수 함수 테스트만 돈다.
#![cfg_attr(not(any(target_os = "android", target_os = "ios")), allow(dead_code))]

use std::borrow::Cow;
use std::ffi::c_void;
use raw_window_handle::{RawDisplayHandle, RawWindowHandle};
use glass_drops::GlassDrops;
use wgpu::CurrentSurfaceTexture;

mod glass_drops;

#[cfg(target_os = "android")]
mod android;
#[cfg(target_os = "ios")]
mod ios;

pub const MAX_GLASS: usize = 16;
// 셰이더는 모서리 반지름을 vec4 하나에 넷씩 담는다.
const _: () = assert!(MAX_GLASS % 4 == 0);

/// 글씨 뒤, 표지 위에 그리는 것. 값은 Kotlin 의 enum 순서다.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Weather {
    None,
    Rain,
    Snow,
    Dust,
}

/// 글씨 앞, 화면 유리에 그리는 것. 값은 Kotlin 의 enum 순서다.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Screen {
    None,
    Drops,
    Glitch,
    Film,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Camera {
    None,
    Sway,
}

impl Weather {
    fn from_index(i: i32) -> Self {
        match i {
            1 => Self::Rain,
            2 => Self::Snow,
            3 => Self::Dust,
            _ => Self::None,
        }
    }

    fn source(self) -> &'static str {
        match self {
            Self::None => include_str!("weather_none.wgsl"),
            Self::Rain => include_str!("weather_rain.wgsl"),
            Self::Snow => include_str!("weather_snow.wgsl"),
            Self::Dust => include_str!("weather_dust.wgsl"),
        }
    }
}

impl Weather {
    /// 날씨가 표지를 어둡게 하는 정도. 글씨 앞의 층도 같은 값으로 표지를 비춰 두 층의 밝기가 맞는다.
    fn dim(self) -> f32 {
        match self {
            Self::None => 0.85,
            Self::Rain => 0.72,
            Self::Snow => 0.8,
            Self::Dust => 0.76,
        }
    }
}

impl Screen {
    fn from_index(i: i32) -> Self {
        match i {
            1 => Self::Drops,
            2 => Self::Glitch,
            3 => Self::Film,
            _ => Self::None,
        }
    }
}

impl Camera {
    fn from_index(i: i32) -> Self {
        if i == 1 { Self::Sway } else { Self::None }
    }
}

/// 표면 하나가 맡는 층. 글씨 앞의 층은 투명하게 겹쳐 그 아래 글씨가 보인다.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Layer {
    Back,
    Front,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub struct Effects {
    pub weather: Weather,
    pub screen: Screen,
    pub camera: Camera,
    /// 배치 편집 중에는 카메라가 움직이지 않는다. 확대는 그대로 둬 편집 화면이 실제와 같게 한다.
    pub camera_paused: bool,
}

impl Effects {
    fn from_indices(weather: i32, screen: i32, camera: i32, camera_paused: bool) -> Self {
        Self {
            weather: Weather::from_index(weather),
            screen: Screen::from_index(screen),
            camera: Camera::from_index(camera),
            camera_paused,
        }
    }
}

/// 판 개수는 셰이더 파일에 적지 않고 여기서 주입한다. 고른 날씨와 층만 이어 붙여 쓰지 않는 계산을 싣지 않는다.
/// 앞 층은 날씨를 그리지 않으므로 날씨가 바뀌어도 파이프라인을 다시 만들지 않는다.
fn shader_source(layer: Layer, effects: Effects) -> String {
    let (weather, main) = match (layer, effects.screen) {
        (Layer::Back, _) => (effects.weather.source(), include_str!("back.wgsl")),
        // 그리지 않는 자리다. 파이프라인은 있어야 해서 가장 작은 조합을 둔다.
        (Layer::Front, Screen::None) => (Weather::None.source(), include_str!("back.wgsl")),
        (Layer::Front, Screen::Drops) => ("", include_str!("front_drops.wgsl")),
        (Layer::Front, Screen::Glitch) => ("", include_str!("front_glitch.wgsl")),
        (Layer::Front, Screen::Film) => ("", include_str!("front_film.wgsl")),
    };
    format!("const MAX_GLASS: u32 = {MAX_GLASS}u;\n{}\n{weather}\n{main}", include_str!("common.wgsl"))
}

/// 흔들림 폭(화면 대비).
const SWAY_AMPLITUDE: [f32; 2] = [0.025, 0.01];
/// 천천히 다가갔다 물러나는 폭. 확대 쪽으로만 움직여 [SWAY_ZOOM] 이 만든 여유를 줄이지 않는다.
const SWAY_BREATH: f32 = 0.03;
/// 흔드는 만큼 표지를 더 키워 가장자리의 빈 곳이 보이지 않게 한다. 한쪽 여유가 (배율 - 1) / 2 다.
const SWAY_ZOOM: f32 = 1.0 + 2.0 * SWAY_AMPLITUDE[0];
const _: () = assert!(SWAY_AMPLITUDE[1] <= SWAY_AMPLITUDE[0]);

/// 주기가 서로 맞지 않는 사인을 섞어 같은 궤적이 반복돼 보이지 않게 한다.
fn sway_offset(time: f32) -> [f32; 2] {
    use std::f32::consts::TAU;
    let x = 0.7 * (TAU * time / 14.0).sin() + 0.3 * (TAU * time / 6.0 + 1.3).sin();
    let y = (TAU * time / 11.0 + 0.7).sin();
    [SWAY_AMPLITUDE[0] * x, SWAY_AMPLITUDE[1] * y]
}

/// 1 에서 1 + [SWAY_BREATH] 사이.
fn sway_breath(time: f32) -> f32 {
    use std::f32::consts::TAU;
    1.0 + SWAY_BREATH * (0.5 - 0.5 * (TAU * time / 19.0).cos())
}

/// 카메라를 얹은 뒤의 보기. 흔들림은 표지와 날씨만 움직이고 화면 위 판은 움직이지 않는다.
fn camera_view(view: &View, effects: &Effects, time: f32) -> View {
    if effects.camera == Camera::None {
        return *view;
    }
    let (offset, breath) = if effects.camera_paused { ([0.0, 0.0], 1.0) } else { (sway_offset(time), sway_breath(time)) };
    View {
        zoom: view.zoom * SWAY_ZOOM * breath,
        center: view.center,
        shift: [view.shift[0] + offset[0], view.shift[1] + offset[1]],
    }
}

/// 글씨 앞의 층은 아래가 비쳐야 한다. 투명하게 합성할 수 없는 표면이면 그 층을 띄우지 않는다.
/// 셰이더는 premultiplied 로 내놓는다 — Metal 이 PostMultiplied 로 알리는 레이어도 Core Animation 은
/// premultiplied 로 합성한다.
fn front_alpha_mode(modes: &[wgpu::CompositeAlphaMode]) -> Option<wgpu::CompositeAlphaMode> {
    use wgpu::CompositeAlphaMode::*;
    [PreMultiplied, Inherit, PostMultiplied].into_iter().find(|m| modes.contains(m))
}

/// 물방울을 고르면 초점이 유리에 맞은 것처럼 표지를 살짝 흐린다(화면 높이 대비 반경). 표지가 선명하면 방울이
/// 비추는 상도 주변과 똑같이 선명해 방울이 배경에 묻힌다. 방울 안은 흐리지 않은 표지를 비춘다.
fn cover_blur(effects: &Effects) -> f32 {
    if effects.screen == Screen::Drops { 0.006 } else { 0.0 }
}

fn draws_drops(layer: Layer, effects: Effects) -> bool {
    layer == Layer::Front && effects.screen == Screen::Drops
}

const DROPS_SEED: u64 = 0x9E37_79B9_7F4A_7C15;
const MAX_DROP_INSTANCES: usize = glass_drops::MAX_DROPS + glass_drops::MAX_DROPLETS + glass_drops::MAX_STREAKS;

/// 방울 하나가 x, y, 반지름, 세로로 늘어난 배율이다. 가만히 있는 방울은 거의 둥글고, 미끄러지는 방울만 길어진다.
/// 물막 토막은 배율을 음수로 넘겨 셰이더가 방울 모양 대신 가는 줄로 그리게 한다. 물막을 먼저 그려 방울이 그 위에 얹힌다.
/// [out] 을 비우고 채워 그릴 방울 수를 돌려준다. 매 프레임 새로 할당하지 않게 렌더러가 버퍼를 들고 있다.
fn drop_instances(drops: &GlassDrops, out: &mut Vec<u8>) -> u32 {
    let streaks = drops.streaks.iter().filter(|s| s.width() > 0.0002).map(|s| {
        let half = ((s.bottom - s.top) / 2.0).max(s.width());
        [s.x, (s.top + s.bottom) / 2.0, s.width(), -half / s.width()]
    });
    let all = streaks
        .chain(drops.droplets.iter().map(|p| [p.x, p.y, p.r, 1.0]))
        .chain(drops.drops.iter().map(|d| [d.x, d.y, d.r, 1.05 + (d.momentum * 8.0).min(0.8)]))
        .take(MAX_DROP_INSTANCES);
    out.clear();
    let mut count = 0;
    for instance in all {
        for v in instance {
            out.extend_from_slice(&v.to_ne_bytes());
        }
        count += 1;
    }
    count
}

/// uniform, 표지 텍스처, 샘플러를 어느 단계에서 읽는지. 물방울은 방울 자리를 vertex 단계에서 화면 크기로 바꾼다.
const BINDING_VISIBILITY: [wgpu::ShaderStages; 3] =
    [wgpu::ShaderStages::VERTEX_FRAGMENT, wgpu::ShaderStages::FRAGMENT, wgpu::ShaderStages::FRAGMENT];

const UNIFORM_FLOATS: usize = 4 * (5 + MAX_GLASS + MAX_GLASS / 4);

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

/// 깨진 덩어리. 위아래는 화면 높이 대비, 좌우와 밀림은 화면 너비 대비다. 세기가 0 이면 덩어리가 없다.
#[derive(Clone, Copy, Debug, Default, PartialEq)]
pub struct Glitch {
    pub top: f32,
    pub bottom: f32,
    pub left: f32,
    pub right: f32,
    pub shift: f32,
    pub strength: f32,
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
    glitch: &Glitch,
    cover_blur: f32,
    dim: f32,
    glass: &[Glass],
) -> [f32; UNIFORM_FLOATS] {
    let count = glass.len().min(MAX_GLASS);
    let mut out = [0f32; UNIFORM_FLOATS];
    out[0..4].copy_from_slice(&[resolution[0], resolution[1], time, count as f32]);
    out[4..8].copy_from_slice(&[cover_size[0], cover_size[1], view.zoom, GLASS_BLUR]);
    out[8..12].copy_from_slice(&[view.center[0], view.center[1], view.shift[0], view.shift[1]]);
    out[12..16].copy_from_slice(&[glitch.top, glitch.bottom, glitch.shift, glitch.strength]);
    out[16..20].copy_from_slice(&[glitch.left, glitch.right, cover_blur, dim]);
    for (i, g) in glass.iter().take(count).enumerate() {
        let base = 20 + i * 4;
        out[base..base + 4].copy_from_slice(&[g.x, g.y, g.w, g.h]);
        out[20 + MAX_GLASS * 4 + i] = g.radius;
    }
    out
}

/// 상자 필터로 한 단계씩 줄인 mip 사슬. 원본 다음 단계부터 1px 까지다.
fn mip_chain(rgba: &[u8], width: u32, height: u32) -> Vec<(u32, u32, Vec<u8>)> {
    let mut levels: Vec<(u32, u32, Vec<u8>)> = Vec::new();
    let (mut w, mut h) = (width, height);
    while w > 1 || h > 1 {
        let src: &[u8] = levels.last().map_or(rgba, |level| &level.2);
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
        (w, h) = (nw, nh);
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
    layout: wgpu::PipelineLayout,
    pipeline: wgpu::RenderPipeline,
    bind_group: wgpu::BindGroup,
    uniforms: wgpu::Buffer,
    cover_size: [f32; 2],
    layer: Layer,
    effects: Effects,
    view: View,
    glitch: Glitch,
    glass: Vec<Glass>,
    /// 물방울을 그리는 앞 층에서만 있다.
    drops: Option<GlassDrops>,
    drop_instances: wgpu::Buffer,
    drop_bytes: Vec<u8>,
    last_time: Option<f32>,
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
        layer: Layer,
        effects: Effects,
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
        if layer == Layer::Front {
            config.alpha_mode = front_alpha_mode(&caps.alpha_modes)?;
        }
        surface.configure(&device, &config);

        // 원본은 받은 그대로 올리고 줄인 단계만 새로 만든다. 큰 표지는 한 장에 16MB 라 복사하면 그만큼 순간 메모리가 오른다.
        // 앞 층은 표지를 원래 크기로만 읽는다. 흐린 단계는 뒤 층만 쓴다.
        let mips = if layer == Layer::Front { Vec::new() } else { mip_chain(cover, cover_w, cover_h) };
        let texture = device.create_texture(&wgpu::TextureDescriptor {
            label: None,
            size: wgpu::Extent3d { width: cover_w, height: cover_h, depth_or_array_layers: 1 },
            mip_level_count: 1 + mips.len() as u32,
            sample_count: 1,
            dimension: wgpu::TextureDimension::D2,
            format: wgpu::TextureFormat::Rgba8Unorm,
            usage: wgpu::TextureUsages::TEXTURE_BINDING | wgpu::TextureUsages::COPY_DST,
            view_formats: &[],
        });
        let levels = std::iter::once((cover_w, cover_h, cover)).chain(mips.iter().map(|(w, h, d)| (*w, *h, d.as_slice())));
        for (level, (w, h, data)) in levels.enumerate() {
            queue.write_texture(
                wgpu::TexelCopyTextureInfo {
                    texture: &texture,
                    mip_level: level as u32,
                    origin: wgpu::Origin3d::ZERO,
                    aspect: wgpu::TextureAspect::All,
                },
                data,
                wgpu::TexelCopyBufferLayout { offset: 0, bytes_per_row: Some(w * 4), rows_per_image: Some(h) },
                wgpu::Extent3d { width: w, height: h, depth_or_array_layers: 1 },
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
                    visibility: BINDING_VISIBILITY[0],
                    ty: wgpu::BindingType::Buffer {
                        ty: wgpu::BufferBindingType::Uniform,
                        has_dynamic_offset: false,
                        min_binding_size: None,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 1,
                    visibility: BINDING_VISIBILITY[1],
                    ty: wgpu::BindingType::Texture {
                        sample_type: wgpu::TextureSampleType::Float { filterable: true },
                        view_dimension: wgpu::TextureViewDimension::D2,
                        multisampled: false,
                    },
                    count: None,
                },
                wgpu::BindGroupLayoutEntry {
                    binding: 2,
                    visibility: BINDING_VISIBILITY[2],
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
        let pipeline = build_pipeline(&device, &layout, format, &shader_source(layer, effects), draws_drops(layer, effects))?;
        let drop_instances = device.create_buffer(&wgpu::BufferDescriptor {
            label: None,
            size: (MAX_DROP_INSTANCES * 16) as u64,
            usage: wgpu::BufferUsages::VERTEX | wgpu::BufferUsages::COPY_DST,
            mapped_at_creation: false,
        });

        Some(Self {
            window,
            surface,
            device,
            queue,
            config,
            layout,
            pipeline,
            bind_group,
            uniforms,
            cover_size: [cover_w as f32, cover_h as f32],
            layer,
            effects,
            view: View::default(),
            glitch: Glitch::default(),
            glass: Vec::new(),
            drops: draws_drops(layer, effects).then(|| GlassDrops::new(1.0, DROPS_SEED)),
            drop_instances,
            drop_bytes: Vec::with_capacity(MAX_DROP_INSTANCES * 16),
            last_time: None,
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

    fn set_glitch(&mut self, glitch: Glitch) {
        self.glitch = glitch;
    }

    fn set_effects(&mut self, effects: Effects) {
        let old = self.effects;
        self.effects = effects;
        if shader_source(self.layer, old) != shader_source(self.layer, effects) {
            let instanced = draws_drops(self.layer, effects);
            let source = shader_source(self.layer, effects);
            // 만들지 못하면 앞의 이펙트를 그대로 그린다. 앱이 죽는 것보다 낫다.
            match build_pipeline(&self.device, &self.layout, self.config.format, &source, instanced) {
                Some(pipeline) => {
                    self.pipeline = pipeline;
                    // 이미 방울을 그리던 층이면 맺힌 방울을 그대로 둔다.
                    if !instanced {
                        self.drops = None;
                    } else if self.drops.is_none() {
                        self.drops = Some(GlassDrops::new(1.0, DROPS_SEED));
                    }
                }
                None => self.effects = Effects { weather: old.weather, screen: old.screen, ..effects },
            }
        }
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
            &camera_view(&self.view, &self.effects, time),
            &self.glitch,
            cover_blur(&self.effects),
            self.effects.weather.dim(),
            if self.layer == Layer::Back { &self.glass } else { &[] },
        );
        let mut bytes = [0u8; UNIFORM_FLOATS * 4];
        for (i, v) in values.iter().enumerate() {
            bytes[i * 4..i * 4 + 4].copy_from_slice(&v.to_ne_bytes());
        }
        self.queue.write_buffer(&self.uniforms, 0, &bytes);

        let dt = self.last_time.map_or(0.0, |last| time - last);
        self.last_time = Some(time);
        let mut drop_count = 0;
        if let Some(drops) = self.drops.as_mut() {
            drops.height = self.config.height as f32 / self.config.width as f32;
            drops.step(dt);
            drop_count = drop_instances(drops, &mut self.drop_bytes);
            self.queue.write_buffer(&self.drop_instances, 0, &self.drop_bytes);
        }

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
                        load: wgpu::LoadOp::Clear(wgpu::Color::TRANSPARENT),
                        store: wgpu::StoreOp::Store,
                    },
                })],
                depth_stencil_attachment: None,
                timestamp_writes: None,
                occlusion_query_set: None,
                multiview_mask: None,
            });
            // 화면 이펙트가 없으면 앞 층은 투명으로만 비운다. 플랫폼은 그때 층을 아예 두지 않는다.
            if self.drops.is_some() {
                if drop_count > 0 {
                    pass.set_pipeline(&self.pipeline);
                    pass.set_bind_group(0, &self.bind_group, &[]);
                    pass.set_vertex_buffer(0, self.drop_instances.slice(..));
                    pass.draw(0..4, 0..drop_count);
                }
            } else if !(self.layer == Layer::Front && self.effects.screen == Screen::None) {
                pass.set_pipeline(&self.pipeline);
                pass.set_bind_group(0, &self.bind_group, &[]);
                pass.draw(0..3, 0..1);
            }
        }
        self.queue.submit(Some(encoder.finish()));
        self.queue.present(frame);
    }
}

/// 물방울은 방울마다 사각형 하나를 겹쳐 그리고, 나머지는 화면을 덮는 삼각형 하나를 그린다.
/// 만들지 못하면 None 이다. wgpu 는 검증 오류를 기본으로 panic 으로 다루고, panic 은 abort 라 앱 전체가 죽는다.
fn build_pipeline(
    device: &wgpu::Device,
    layout: &wgpu::PipelineLayout,
    format: wgpu::TextureFormat,
    source: &str,
    instanced: bool,
) -> Option<wgpu::RenderPipeline> {
    let validation = device.push_error_scope(wgpu::ErrorFilter::Validation);
    // 셰이더를 백엔드 언어로 바꾸거나 드라이버가 컴파일하다 실패하면 Validation 이 아니라 Internal 이다.
    let internal = device.push_error_scope(wgpu::ErrorFilter::Internal);
    let shader = device.create_shader_module(wgpu::ShaderModuleDescriptor {
        label: None,
        source: wgpu::ShaderSource::Wgsl(Cow::Owned(source.to_owned())),
    });
    let instance_layout = Some(wgpu::VertexBufferLayout {
        array_stride: 16,
        step_mode: wgpu::VertexStepMode::Instance,
        attributes: &wgpu::vertex_attr_array![0 => Float32x4],
    });
    let (vs, fs, buffers, topology, blend) = if instanced {
        (
            "vs_drop",
            "fs_drop",
            std::slice::from_ref(&instance_layout),
            wgpu::PrimitiveTopology::TriangleStrip,
            Some(wgpu::BlendState::PREMULTIPLIED_ALPHA_BLENDING),
        )
    } else {
        ("vs_main", "fs_main", &[][..], wgpu::PrimitiveTopology::TriangleList, None)
    };
    let pipeline = device.create_render_pipeline(&wgpu::RenderPipelineDescriptor {
        label: None,
        layout: Some(layout),
        vertex: wgpu::VertexState {
            module: &shader,
            entry_point: Some(vs),
            buffers,
            compilation_options: Default::default(),
        },
        fragment: Some(wgpu::FragmentState {
            module: &shader,
            entry_point: Some(fs),
            compilation_options: Default::default(),
            targets: &[Some(wgpu::ColorTargetState { format, blend, write_mask: wgpu::ColorWrites::ALL })],
        }),
        primitive: wgpu::PrimitiveState { topology, ..Default::default() },
        depth_stencil: None,
        multisample: wgpu::MultisampleState::default(),
        multiview_mask: None,
        cache: None,
    });
    // 쌓은 반대 순서로 꺼낸다.
    let internal = pollster::block_on(internal.pop());
    let validation = pollster::block_on(validation.pop());
    if let Some(error) = internal.or(validation) {
        log::error!("pipeline: {error}");
        return None;
    }
    Some(pipeline)
}

#[cfg(test)]
mod tests {
    use super::*;

    const WEATHERS: [Weather; 4] = [Weather::None, Weather::Rain, Weather::Snow, Weather::Dust];
    const SCREENS: [Screen; 4] = [Screen::None, Screen::Drops, Screen::Glitch, Screen::Film];

    fn effects(weather: Weather, screen: Screen) -> Effects {
        Effects { weather, screen, camera: Camera::None, camera_paused: false }
    }

    #[test]
    fn mip_chain_ends_at_one_pixel_and_averages() {
        let rgba = [0, 0, 0, 255, 255, 255, 255, 255, 0, 0, 0, 255, 255, 255, 255, 255];
        let mips = mip_chain(&rgba, 2, 2);
        assert_eq!(mips.len(), 1);
        assert_eq!((mips[0].0, mips[0].1), (1, 1));
        assert_eq!(mips[0].2, vec![128, 128, 128, 255]);
    }

    #[test]
    fn mip_chain_halves_non_square_until_one() {
        let mips = mip_chain(&vec![0u8; 4 * 2 * 4], 4, 2);
        let sizes: Vec<_> = mips.iter().map(|m| (m.0, m.1)).collect();
        assert_eq!(sizes, vec![(2, 1), (1, 1)]);
    }

    #[test]
    fn every_layer_and_effect_combination_parses_and_validates() {
        for layer in [Layer::Back, Layer::Front] {
            for weather in WEATHERS {
                for screen in SCREENS {
                    let source = shader_source(layer, effects(weather, screen));
                    let module = naga::front::wgsl::parse_str(&source)
                        .unwrap_or_else(|e| panic!("{layer:?} {weather:?} {screen:?}: {}", e.emit_to_string(&source)));
                    naga::valid::Validator::new(naga::valid::ValidationFlags::all(), naga::valid::Capabilities::empty())
                        .validate(&module)
                        .unwrap_or_else(|e| panic!("{layer:?} {weather:?} {screen:?}: {e:?}"));
                    let entries: Vec<_> = module.entry_points.iter().map(|e| e.name.as_str()).collect();
                    let expected = if draws_drops(layer, effects(weather, screen)) { ["vs_drop", "fs_drop"] } else { ["vs_main", "fs_main"] };
                    assert!(expected.iter().all(|e| entries.contains(e)), "{layer:?} {screen:?}: {entries:?}");
                }
            }
        }
    }

    /// 문법이 맞아도 바인딩을 보지 못하는 단계에서 읽으면 기기에서 파이프라인을 만들 때 실패한다.
    #[test]
    fn every_stage_that_reads_a_binding_can_see_it() {
        for layer in [Layer::Back, Layer::Front] {
            for weather in WEATHERS {
                for screen in SCREENS {
                    let source = shader_source(layer, effects(weather, screen));
                    let module = naga::front::wgsl::parse_str(&source).unwrap();
                    let info = naga::valid::Validator::new(naga::valid::ValidationFlags::all(), naga::valid::Capabilities::empty())
                        .validate(&module)
                        .unwrap();
                    for (i, ep) in module.entry_points.iter().enumerate() {
                        let stage = match ep.stage {
                            naga::ShaderStage::Vertex => wgpu::ShaderStages::VERTEX,
                            naga::ShaderStage::Fragment => wgpu::ShaderStages::FRAGMENT,
                            _ => continue,
                        };
                        for (handle, var) in module.global_variables.iter() {
                            let Some(binding) = &var.binding else { continue };
                            if info.get_entry_point(i)[handle].is_empty() {
                                continue;
                            }
                            assert!(
                                BINDING_VISIBILITY[binding.binding as usize].contains(stage),
                                "{layer:?} {screen:?}: {} reads binding {} in {stage:?}",
                                ep.name,
                                binding.binding,
                            );
                        }
                    }
                }
            }
        }
    }

    #[test]
    fn cover_blurs_only_under_drops() {
        for screen in SCREENS {
            let blur = cover_blur(&effects(Weather::Rain, screen));
            assert_eq!(blur > 0.0, screen == Screen::Drops, "{screen:?}");
        }
    }

    #[test]
    fn front_layer_shader_ignores_weather() {
        for screen in SCREENS {
            let rain = shader_source(Layer::Front, effects(Weather::Rain, screen));
            let snow = shader_source(Layer::Front, effects(Weather::Snow, screen));
            assert_eq!(rain, snow, "{screen:?}");
        }
    }

    #[test]
    fn back_layer_shader_ignores_screen_effect() {
        let film = shader_source(Layer::Back, effects(Weather::Rain, Screen::Film));
        let none = shader_source(Layer::Back, effects(Weather::Rain, Screen::None));
        assert_eq!(film, none);
    }

    #[test]
    fn effect_indices_follow_kotlin_enum_order_and_fall_back_to_none() {
        let e = Effects::from_indices(2, 3, 1, true);
        assert_eq!((e.weather, e.screen, e.camera, e.camera_paused), (Weather::Snow, Screen::Film, Camera::Sway, true));
        let unknown = Effects::from_indices(9, -1, 5, false);
        assert_eq!((unknown.weather, unknown.screen, unknown.camera), (Weather::None, Screen::None, Camera::None));
    }

    #[test]
    fn sway_never_reveals_cover_edge() {
        let margin = (SWAY_ZOOM - 1.0) / 2.0;
        for step in 0..20_000 {
            let o = sway_offset(step as f32 * 0.05);
            assert!(o[0].abs() <= margin + 1e-6 && o[1].abs() <= margin + 1e-6, "{o:?} at {step}");
            let b = sway_breath(step as f32 * 0.05);
            assert!((1.0..=1.0 + SWAY_BREATH + 1e-6).contains(&b), "{b} at {step}");
        }
    }

    #[test]
    fn camera_pauses_motion_but_keeps_zoom() {
        let view = View { zoom: 1.5, center: [0.4, 0.6], shift: [0.01, 0.0] };
        let mut e = effects(Weather::None, Screen::None);
        assert_eq!(camera_view(&view, &e, 7.0), view);

        e.camera = Camera::Sway;
        e.camera_paused = true;
        let paused = camera_view(&view, &e, 7.0);
        assert_eq!(paused.zoom, 1.5 * SWAY_ZOOM);
        assert_eq!(paused.shift, view.shift);

        e.camera_paused = false;
        assert_ne!(camera_view(&view, &e, 7.0).shift, view.shift);
    }

    #[test]
    fn front_layer_needs_a_transparent_alpha_mode() {
        use wgpu::CompositeAlphaMode::*;
        assert_eq!(front_alpha_mode(&[Opaque]), None);
        assert_eq!(front_alpha_mode(&[Opaque, PostMultiplied]), Some(PostMultiplied));
        assert_eq!(front_alpha_mode(&[Opaque, Inherit, PreMultiplied]), Some(PreMultiplied));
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
        let glitch = Glitch { top: 0.3, bottom: 0.35, left: 0.2, right: 0.5, shift: 0.02, strength: 1.0 };
        let u = pack_uniforms([800.0, 400.0], 2.0, [1024.0, 1024.0], &view, &glitch, 0.006, 0.72, &glass);
        assert_eq!(UNIFORM_FLOATS, 100);
        assert_eq!(&u[0..4], &[800.0, 400.0, 2.0, MAX_GLASS as f32]);
        assert_eq!(&u[4..8], &[1024.0, 1024.0, 1.5, GLASS_BLUR]);
        assert_eq!(&u[8..12], &[0.4, 0.6, 0.01, -0.01]);
        assert_eq!(&u[12..16], &[0.3, 0.35, 0.02, 1.0]);
        assert_eq!(&u[16..20], &[0.2, 0.5, 0.006, 0.72]);
        assert_eq!(&u[20..24], &[0.1, 0.2, 0.3, 0.4]);
        assert_eq!(u[20 + MAX_GLASS * 4], 0.05);
    }
}
