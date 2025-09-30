#ifndef CT_C24_LW_LIBRARIES_NORDCODER_READ_PREPARE_DATA_H
#define CT_C24_LW_LIBRARIES_NORDCODER_READ_PREPARE_DATA_H

#include <libavcodec/avcodec.h>
#include <libavformat/avformat.h>

#include <fftw3.h>
#include <stdint.h>

int32_t open_audio_safe(AVFormatContext *context, const char *path);
int32_t get_converted_complex_data(AVFormatContext *format_context, uint8_t *raw_data, fftw_complex **result, int32_t real_length);
int32_t open_file_and_read_data(AVFormatContext *format_context, uint8_t **res1, uint8_t **res2, int32_t *sample_rate1, int32_t *real_length1, int32_t *real_length2, int32_t flag);

#endif	  // CT_C24_LW_LIBRARIES_NORDCODER_READ_PREPARE_DATA_H
