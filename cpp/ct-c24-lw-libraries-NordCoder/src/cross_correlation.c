#include "../return_codes.h"

#include <fftw3.h>
#include <math.h>
#include <stdint.h>
#include <string.h>

int32_t cross_correlation_fftw(fftw_complex *x, fftw_complex *y, int32_t n1, int32_t n2, int32_t *result_index)
{
	fftw_plan plan = NULL;
	int32_t N = n1 + n2 - 1;
	int32_t return_code = SUCCESS;
	fftw_complex *x_ext = NULL;
	x_ext = (fftw_complex *)fftw_malloc(N * sizeof(fftw_complex));
	fftw_complex *y_ext = NULL;
	y_ext = (fftw_complex *)fftw_malloc(N * sizeof(fftw_complex));
	fftw_complex *X = NULL;
	X = (fftw_complex *)fftw_malloc(N * sizeof(fftw_complex));
	fftw_complex *Y = NULL;
	Y = (fftw_complex *)fftw_malloc(N * sizeof(fftw_complex));
	fftw_complex *result = NULL;
	result = (fftw_complex *)fftw_malloc(N * sizeof(fftw_complex));

	if (!x_ext || !y_ext || !X || !Y || !result)
	{
		fprintf(stderr, "failed to allocate memory");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}

	memset(*x_ext, 0, N * sizeof(fftw_complex));
	memset(*y_ext, 0, N * sizeof(fftw_complex));
	memcpy(*x_ext, *x, n1 * sizeof(*x));
	memcpy(*y_ext, *y, n2 * sizeof(*y));

	plan = fftw_plan_dft_1d(N, x_ext, X, FFTW_FORWARD, FFTW_ESTIMATE);
	fftw_execute(plan);
	plan = fftw_plan_dft_1d(N, y_ext, Y, FFTW_FORWARD, FFTW_ESTIMATE);
	fftw_execute(plan);

	for (int32_t i = 0; i < N; i++)
	{
		Y[i][1] *= -1;
		result[i][0] = (X[i][0] * Y[i][0] - X[i][1] * Y[i][1]) / N;
		result[i][1] = (X[i][0] * Y[i][1] + X[i][1] * Y[i][0]) / N;
	}

	plan = fftw_plan_dft_1d(N, result, result, FFTW_BACKWARD, FFTW_ESTIMATE);
	fftw_execute(plan);

	double max = 0;
	int32_t res_index = 0;
	for (int32_t i = 0; i < N; i++)
	{
		double cur = sqrt(pow(result[i][0], 2) + pow(result[i][1], 2));
		if (cur > max)
		{
			res_index = i;
			max = cur;
		}
	}
	*result_index = res_index;
cleanup:
	if (plan)
		fftw_destroy_plan(plan);
	if (X)
		fftw_free(X);
	if (Y)
		fftw_free(Y);
	if (x_ext)
		fftw_free(x_ext);
	if (y_ext)
		fftw_free(y_ext);
	if (result)
		fftw_free(result);
	return return_code;
}

int32_t process_index(int32_t index, int32_t real_length1, int32_t real_length2)
{
	int32_t max_length = real_length1 > real_length2 ? real_length1 : real_length2;
	int32_t min_length = real_length1 < real_length2 ? real_length1 : real_length2;
	if (index > max_length)
	{
		index = -(max_length - (index - min_length) - 1);
	}
	return index;
}
