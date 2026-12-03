#include <stdint.h>
#include <stddef.h>

void *wgpu_rain_create(void *view, uint32_t width, uint32_t height,
                       const uint8_t *cover, size_t cover_len,
                       uint32_t cover_w, uint32_t cover_h);
void wgpu_rain_resize(void *handle, uint32_t width, uint32_t height);
void wgpu_rain_render(void *handle, float time);
void wgpu_rain_destroy(void *handle);
