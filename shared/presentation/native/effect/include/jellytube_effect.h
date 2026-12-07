#ifndef JELLYTUBE_EFFECT_H
#define JELLYTUBE_EFFECT_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

/* view 는 UIView 포인터다. 호출자가 destroy 때까지 뷰를 붙들고 있어야 한다.
 * weather·screen·camera 는 Kotlin enum 의 순서다. 렌더러를 만들 수 없으면 null 이다. */
void *jt_effect_create(void *view, uint32_t width, uint32_t height,
                       const uint8_t *cover, size_t cover_len, uint32_t cover_w, uint32_t cover_h,
                       int32_t weather, int32_t screen, int32_t camera, bool camera_paused);
void jt_effect_resize(void *handle, uint32_t width, uint32_t height);
void jt_effect_set_view(void *handle, float zoom, float center_x, float center_y, float shift_x, float shift_y);
/* 판 하나가 x, y, w, h, radius 다섯 값이다. */
void jt_effect_set_glass(void *handle, const float *values, size_t len);
/* 고른 이펙트를 만들지 못하면 false 다. 렌더러를 만들지 못했을 때처럼 표지만 띄운다. */
bool jt_effect_set_effects(void *handle, int32_t weather, int32_t screen, int32_t camera, bool camera_paused);
/* 위아래는 화면 높이 대비, 좌우와 밀림은 화면 너비 대비다. strength 가 0 이면 덩어리가 없다. */
void jt_effect_set_glitch(void *handle, float top, float bottom, float left, float right, float shift, float strength);
void jt_effect_render(void *handle, float time);
void jt_effect_destroy(void *handle);

#endif
