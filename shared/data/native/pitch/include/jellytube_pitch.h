#ifndef JELLYTUBE_PITCH_H
#define JELLYTUBE_PITCH_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

/* index 는 1부터다. false 를 돌려주면 남은 조각을 추론하지 않고 실패한다. */
typedef bool (*jt_pitch_on_chunk)(void *context, uint32_t index, uint32_t count);

/* pcm 은 rate_in Hz 모노다. 16kHz 로 바꿔 10ms 마다 음정(Hz, 무성은 0)을 *out 에 담는다.
 * 실패하면 false 이고 *error 에 메시지가 담긴다. 둘 다 아래 free 로 푼다. */
bool jt_pitch_estimate(const char *model, const float *pcm, size_t len, uint32_t rate_in,
                       uint32_t chunk_seconds, float threshold,
                       jt_pitch_on_chunk on_chunk, void *context,
                       float **out, size_t *out_len, char **error);
/* 채널을 평균해 모노로 섞는다. out 은 frames 개를 받을 자리다. 입력이 맞지 않으면 false 다. */
bool jt_pitch_downmix(const float *interleaved, size_t frames, uint32_t channels, float *out);
void jt_pitch_free_f0(float *f0, size_t len);
void jt_pitch_free_error(char *error);

#endif
