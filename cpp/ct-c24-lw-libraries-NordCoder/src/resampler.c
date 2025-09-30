#include "../return_codes.h"
#include <libavformat/avformat.h>
#include <libavutil/mathematics.h>
#include <libavutil/samplefmt.h>
#include <libswresample/swresample.h>

int32_t resample(AVFormatContext *format_context, uint8_t *data, uint8_t **result, int32_t target_sample_rate, int32_t real_length, int32_t *real_length_after_resampling)
{
	SwrContext *swr = NULL;
	int32_t return_code = SUCCESS;
	int32_t audio_stream_index = av_find_best_stream(format_context, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
	if (audio_stream_index < 0)
	{
		fprintf(stderr, "failed to find audio stream");
		return_code = ERROR_DATA_INVALID;
		goto cleanup;
	}
	int32_t cur_sample_rate = format_context->streams[audio_stream_index]->codecpar->sample_rate;
	int32_t check = swr_alloc_set_opts2(
		&swr,
		&(AVChannelLayout)AV_CHANNEL_LAYOUT_MONO,
		format_context->streams[audio_stream_index]->codecpar->format,
		target_sample_rate,
		&(AVChannelLayout)AV_CHANNEL_LAYOUT_MONO,
		format_context->streams[audio_stream_index]->codecpar->format,
		cur_sample_rate,
		0,
		NULL);
	if (check < 0)
	{
		fprintf(stderr, "failed to allocate resampler context");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	check = swr_init(swr);
	if (check < 0)
	{
		fprintf(stderr, "failed to initiate resampler");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	*real_length_after_resampling =
		av_rescale_rnd(swr_get_delay(swr, cur_sample_rate) + real_length, target_sample_rate, cur_sample_rate, AV_ROUND_UP);

	*result = malloc(
		*real_length_after_resampling * av_get_bytes_per_sample(format_context->streams[audio_stream_index]->codecpar->format));
	if (result == NULL)
	{
		fprintf(stderr, "failed to allocate memory");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	*real_length_after_resampling = swr_convert(swr, result, *real_length_after_resampling, (const uint8_t **)&data, real_length);
	if (*real_length_after_resampling < 0)
	{
		fprintf(stderr, "failed to resample");
		return_code = ERROR_UNKNOWN;
	}
cleanup:
	if (swr)
		swr_free(&swr);
	return return_code;
}
