#include "cross_correlation.h"
#include "read_prepare_data.h"
#include "resampler.h"
#include "return_codes.h"
#include <libavformat/avformat.h>
#include <libavutil/frame.h>

#include <fftw3.h>
#include <stdio.h>

int main(int argc, char *argv[])
{
	av_log_set_level(AV_LOG_FATAL);
	int32_t return_code = SUCCESS;
	AVFormatContext *format_context1 = NULL, *format_context2 = NULL;
	int32_t sample_rate1 = 0, sample_rate2 = 0, real_length1, real_length2;
	fftw_complex *complex_data1 = NULL;
	fftw_complex *complex_data2 = NULL;
	uint8_t *raw_data_1 = NULL, *raw_data_2 = NULL;
	format_context1 = avformat_alloc_context();
	format_context2 = avformat_alloc_context();
	if (!format_context1 || !format_context2)
	{
		return_code = ERROR_UNKNOWN;
		fprintf(stderr, "Failed to allocate AVFormatContext\n");
		goto cleanup;
	}
	int check;
	if (argc == 2)
	{
		check = open_audio_safe(format_context1, argv[1]);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = open_file_and_read_data(format_context1, &raw_data_1, &raw_data_2, &sample_rate1, &real_length1, &real_length2, 1);
		sample_rate2 = sample_rate1;
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		int audio_stream = av_find_best_stream(format_context1, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
		if (audio_stream < 0)
		{
			return_code = ERROR_DATA_INVALID;
			goto cleanup;
		}
		int channels_count = format_context1->streams[audio_stream]->codecpar->ch_layout.nb_channels;
		if (channels_count != 2)
		{
			fprintf(stderr, "channels count == %d, must be == 2", channels_count);
			return_code = ERROR_FORMAT_INVALID;
			goto cleanup;
		}
	}
	else if (argc == 3)
	{
		check = open_audio_safe(format_context1, argv[1]);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = open_audio_safe(format_context2, argv[2]);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = open_file_and_read_data(format_context1, &raw_data_1, &raw_data_2, &sample_rate1, &real_length1, &real_length2, 2);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = open_file_and_read_data(format_context2, &raw_data_2, &raw_data_1, &sample_rate2, &real_length2, &real_length1, 2);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
	}
	else
	{
		fprintf(stderr, "usage: 'program <filename1> <filename2>' or 'program <filename>' ");
		return_code = ERROR_ARGUMENTS_INVALID;
		goto cleanup;
	}

	if (sample_rate1 != sample_rate2)
	{
		uint8_t *resampled_data;
		int resampled_real_length;
		if (sample_rate1 > sample_rate2)
		{
			check = resample(format_context2, raw_data_2, &resampled_data, sample_rate1, real_length2, &resampled_real_length);
			if (check != SUCCESS)
			{
				return_code = check;
				goto cleanup;
			}
			real_length2 = resampled_real_length;
			raw_data_2 = resampled_data;
			sample_rate2 = sample_rate1;
		}
		else
		{
			check = resample(format_context1, raw_data_1, &resampled_data, sample_rate2, real_length1, &resampled_real_length);
			if (check != SUCCESS)
			{
				return_code = check;
				goto cleanup;
			}
			real_length1 = resampled_real_length;
			raw_data_1 = resampled_data;
			sample_rate1 = sample_rate2;
		}
	}

	check = get_converted_complex_data(format_context1, raw_data_1, &complex_data1, real_length1);
	if (check != SUCCESS)
	{
		return_code = check;
		goto cleanup;
	}
	check = get_converted_complex_data(argc == 3 ? format_context2 : format_context1, raw_data_2, &complex_data2, real_length2);
	if (check != SUCCESS)
	{
		return_code = check;
		goto cleanup;
	}
	int32_t cross_correlation_result;
	check = cross_correlation_fftw(complex_data1, complex_data2, real_length1, real_length2, &cross_correlation_result);
	if (check != SUCCESS)
	{
		return_code = check;
		goto cleanup;
	}
	int32_t res_index = process_index(cross_correlation_result, real_length1, real_length2);
	int time_delay_ms = res_index / (((double)sample_rate1) / 1000);
	printf("delta: %i samples\nsample rate: %i Hz\ndelta time: %i ms\n", res_index, sample_rate1, time_delay_ms);
cleanup:
	if (format_context1)
		avformat_close_input(&format_context1);
	if (format_context1)
		avformat_free_context(format_context1);
	if (format_context2)
		avformat_close_input(&format_context2);
	if (format_context2)
		avformat_free_context(format_context2);
	if (raw_data_1)
		free(raw_data_1);
	if (raw_data_2)
		free(raw_data_2);
	if (complex_data1)
		fftw_free(complex_data1);
	if (complex_data2)
		fftw_free(complex_data2);
	return return_code;
}
