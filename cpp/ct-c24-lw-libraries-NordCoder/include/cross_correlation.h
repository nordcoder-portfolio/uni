#ifndef CT_C24_LW_LIBRARIES_NORDCODER_CROSS_CORRELATION_H
#define CT_C24_LW_LIBRARIES_NORDCODER_CROSS_CORRELATION_H

#include <fftw3.h>
#include <stdint.h>

int32_t cross_correlation_fftw(fftw_complex *x, fftw_complex *y, int32_t n1, int32_t n2, int32_t *result_index);
int32_t process_index(int32_t index, int32_t real_length1, int32_t real_length2);

#endif	  // CT_C24_LW_LIBRARIES_NORDCODER_CROSS_CORRELATION_H
