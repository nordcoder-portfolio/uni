#include "../return_codes.h"
#include <libavcodec/avcodec.h>
#include <libavcodec/codec.h>
#include <libavcodec/codec_par.h>
#include <libavcodec/packet.h>
#include <libavformat/avformat.h>
#include <libavutil/frame.h>

#include <fftw3.h>
#include <stdint.h>

int32_t open_audio_safe(AVFormatContext *context, const char *path)
{
	if (avformat_open_input(&context, path, NULL, NULL) != 0)
	{
		fprintf(stderr, "Could not open input file %s\n", path);
		return ERROR_CANNOT_OPEN_FILE;
	}
	if (avformat_find_stream_info(context, NULL) < 0)
	{
		fprintf(stderr, "Could not find stream information for input file %s\n", path);
		return ERROR_DATA_INVALID;
	}
	return SUCCESS;
}

int32_t open_codec(AVFormatContext *context, AVCodecContext **codec_context)
{
	int32_t audio_stream_index = av_find_best_stream(context, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
	if (audio_stream_index < 0)
	{
		fprintf(stderr, "failed to find audio stream");
		return ERROR_DATA_INVALID;
	}
	AVCodecParameters *codec_params = context->streams[audio_stream_index]->codecpar;
	const AVCodec *codec = avcodec_find_decoder(codec_params->codec_id);
	if (!codec)
	{
		fprintf(stderr, "failed to find decoder");
		return ERROR_UNKNOWN;
	}
	*codec_context = avcodec_alloc_context3(codec);
	if (!*codec_context)
	{
		fprintf(stderr, "failed to find allocate codec context");
		return ERROR_UNKNOWN;
	}
	int32_t check = avcodec_parameters_to_context(*codec_context, codec_params);
	if (check < 0)
	{
		fprintf(stderr, "failed to pass parameters to codec context");
		return ERROR_UNKNOWN;
	}
	check = avcodec_open2(*codec_context, codec, NULL);
	if (check < 0)
	{
		fprintf(stderr, "failed to open codec");
		return ERROR_UNKNOWN;
	}
	return SUCCESS;
}

int32_t find_audio_channels(AVFormatContext *format_context, AVCodecContext *codec_context, int32_t *channel1, int32_t *channel2, int32_t audio_stream_index)
{
	int32_t return_code = SUCCESS;
	AVPacket *packet = av_packet_alloc();
	AVFrame *frame = av_frame_alloc();
	int32_t check;
	if (!packet || !frame)
	{
		fprintf(stderr, "failed to allocate frame & packet");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	check = av_read_frame(format_context, packet);
	if (check < 0)
	{
		fprintf(stderr, "failed to read packet");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	while (av_read_frame(format_context, packet) >= 0)
	{
		if (packet->stream_index == audio_stream_index)
			break;
	}
	check = avcodec_send_packet(codec_context, packet);
	if (check < 0)
	{
		fprintf(stderr, "failed to send packet in codec");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	check = avcodec_receive_frame(codec_context, frame);
	if (check < 0)
	{
		fprintf(stderr, "failed to send packet in codec");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	uint8_t flag = 0;
	for (int32_t i = 0; i < format_context->streams[audio_stream_index]->codecpar->ch_layout.nb_channels; i++)
	{
		if (frame->data[i])
		{
			if (!flag)
			{
				*channel1 = i;
				flag = 1;
			}
			else
			{
				*channel2 = i;
				break;
			}
		}
	}
cleanup:
	if (frame)
		av_frame_free(&frame);
	if (packet)
		av_packet_free(&packet);
	return return_code;
}

int32_t read_uint8_data(AVFormatContext *format_context, AVCodecContext *codec_context, uint8_t **result, int32_t *real_length, int32_t channel, int32_t audio_stream_index)
{
	int32_t return_code = SUCCESS;
	AVPacket *packet = av_packet_alloc();
	AVFrame *frame = av_frame_alloc();
	int32_t check;
	if (!packet || !frame)
	{
		fprintf(stderr, "failed to allocate frame & packet");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	int64_t size = 64;
	*result = malloc(size * sizeof(uint8_t));
	if (result == NULL)
	{
		fprintf(stderr, "failed to allocate memory");
		return_code = ERROR_UNKNOWN;
		goto cleanup;
	}
	int64_t pointer = 0;
	int32_t bytes_per_sample = av_get_bytes_per_sample(codec_context->sample_fmt);
	while (av_read_frame(format_context, packet) >= 0)
	{
		check = avcodec_send_packet(codec_context, packet);
		if (check < 0)
		{
			fprintf(stderr, "failed to send packet in codec");
			return_code = ERROR_UNKNOWN;
			goto cleanup;
		}
		check = avcodec_receive_frame(codec_context, frame);
		if (check < 0)
		{
			fprintf(stderr, "failed to send packet in codec");
			return_code = ERROR_UNKNOWN;
			goto cleanup;
		}
		if (packet->stream_index == audio_stream_index)
		{
			for (int32_t i = 0; i < frame->nb_samples * bytes_per_sample; i++)
			{
				if (pointer == size)
				{
					if (size * 2 - pointer > frame->nb_samples * bytes_per_sample)
						size *= 2;
					else
						size = pointer + frame->nb_samples * bytes_per_sample;
					uint8_t *temp = realloc(*result, size * sizeof(uint8_t));
					if (temp == NULL)
					{
						fprintf(stderr, "Failed to reallocate memory");
						return ERROR_UNKNOWN;
					}
					*result = temp;
				}
				(*result)[pointer] = frame->data[channel][i];
				pointer++;
			}
		}
	}
	*real_length = pointer / bytes_per_sample;
cleanup:
	if (frame)
		av_frame_free(&frame);
	if (packet)
		av_packet_free(&packet);
	return return_code;
}

int32_t convert_data_to_fftw_complex(int32_t format, uint8_t *data, fftw_complex *result, int64_t data_length)
{
	for (int64_t i = 0; i < data_length; i++)
	{
		if (format == AV_SAMPLE_FMT_U8 || format == AV_SAMPLE_FMT_U8P)
		{
			uint8_t temp = data[i];
			result[i][0] = (double)temp;
		}
		else if (format == AV_SAMPLE_FMT_S16 || format == AV_SAMPLE_FMT_S16P)
		{
			int16_t temp;
			memcpy(&temp, &data[i * 2], sizeof(int16_t));
			result[i][0] = (double)temp;
		}
		else if (format == AV_SAMPLE_FMT_S32 || format == AV_SAMPLE_FMT_S32P)
		{
			int32_t temp;
			memcpy(&temp, &data[i * 4], sizeof(int32_t));
			result[i][0] = (double)temp;
		}
		else if (format == AV_SAMPLE_FMT_FLT || format == AV_SAMPLE_FMT_FLTP)
		{
			float temp;
			memcpy(&temp, &data[i * 4], sizeof(float));
			result[i][0] = (double)temp;
		}
		else if (format == AV_SAMPLE_FMT_DBL || format == AV_SAMPLE_FMT_DBLP)
		{
			double temp;
			memcpy(&temp, &data[i * 8], sizeof(double));
			result[i][0] = (double)temp;
		}
		else if (format == AV_SAMPLE_FMT_S64 || format == AV_SAMPLE_FMT_S64P)
		{
			int64_t temp;
			memcpy(&temp, &data[i * 8], sizeof(int64_t));
			result[i][0] = (double)temp;
		}
		else
		{
			fprintf(stderr, "incorrect sample format");
			return ERROR_DATA_INVALID;
		}
		result[i][1] = 0;
	}
	return SUCCESS;
}

int32_t get_converted_complex_data(AVFormatContext *format_context, uint8_t *raw_data, fftw_complex **result, int64_t real_length)
{
	int32_t stream_index = av_find_best_stream(format_context, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
	if (stream_index < 0)
	{
		fprintf(stderr, "failed to find audio stream");
		return ERROR_DATA_INVALID;
	}
	int32_t data_type = format_context->streams[stream_index]->codecpar->format;
	*result = fftw_malloc(real_length * sizeof(fftw_complex));
	int check = convert_data_to_fftw_complex(data_type, raw_data, *result, real_length);
	if (check != SUCCESS)
		return check;
	return SUCCESS;
}

int32_t open_file_and_read_data(AVFormatContext *format_context, uint8_t **res1, uint8_t **res2, int32_t *sample_rate1, int32_t *real_length1, int32_t *real_length2, int32_t flag)
{
	int32_t check, return_code = SUCCESS;
	AVCodecContext *codec_context = NULL;
	int32_t audio_stream_index = av_find_best_stream(format_context, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
	*sample_rate1 = format_context->streams[audio_stream_index]->codecpar->sample_rate;
	if (audio_stream_index < 0)
	{
		fprintf(stderr, "failed to find audio stream");
		return_code = ERROR_DATA_INVALID;
		goto cleanup;
	}
	check = open_codec(format_context, &codec_context);
	if (check != SUCCESS)
	{
		return_code = check;
		goto cleanup;
	}
	int32_t channel1 = 0;
	int32_t channel2 = 0;
	if (flag == 1)
	{
		check = find_audio_channels(format_context, codec_context, &channel1, &channel2, audio_stream_index);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = av_seek_frame(format_context, -1, 0, AVSEEK_FLAG_BACKWARD);
		if (check < 0)
		{
			return_code = ERROR_UNKNOWN;
			fprintf(stderr, "failed to get codec pointer back to start");
			goto cleanup;
		}
		check = read_uint8_data(format_context, codec_context, res2, real_length2, channel2, audio_stream_index);
		if (check != SUCCESS)
		{
			return_code = check;
			goto cleanup;
		}
		check = av_seek_frame(format_context, -1, 0, AVSEEK_FLAG_BACKWARD);
		if (check < 0)
		{
			return_code = ERROR_UNKNOWN;
			fprintf(stderr, "failed to get codec pointer back to start");
			goto cleanup;
		}
	}
	check = read_uint8_data(format_context, codec_context, res1, real_length1, channel1, audio_stream_index);
	if (check != SUCCESS)
		return_code = check;
cleanup:
	if (codec_context)
		avcodec_free_context(&codec_context);
	return return_code;
}
