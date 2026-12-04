#ifndef JELLYTUBE_EFFECT_H
#define JELLYTUBE_EFFECT_H

#include <stddef.h>
#include <stdint.h>

/* view 는 UIView 포인터다. 호출자가 destroy 때까지 뷰를 붙들고 있어야 한다. */
void *jt_effect_create(void *view, uint32_t width, uint32_t height,
                       const uint8_t *cover, size_t cover_len, uint32_t cover_w, uint32_t cover_h);
void jt_effect_resize(void *handle, uint32_t width, uint32_t height);
void jt_effect_set_view(void *handle, float zoom, float center_x, float center_y, float shift_x, float shift_y);
/* 판 하나가 x, y, w, h, radius 다섯 값이다. */
void jt_effect_set_glass(void *handle, const float *values, size_t len);
void jt_effect_render(void *handle, float time);
void jt_effect_destroy(void *handle);

#endif
