#ifndef CT_C24_LW_LIBRARIES_NORDCODER_RESAMPLER_H
#define CT_C24_LW_LIBRARIES_NORDCODER_RESAMPLER_H

#include <libavformat/avformat.h>

int32_t resample(AVFormatContext *format_context, uint8_t *data, uint8_t **result, int32_t target_sample_rate, int32_t real_length, int32_t *real_length_after_resampling);

#endif	  // CT_C24_LW_LIBRARIES_NORDCODER_RESAMPLER_H
