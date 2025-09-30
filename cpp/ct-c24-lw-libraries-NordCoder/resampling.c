#include "ffmpeg/usr/local/include/libavcodec/avcodec.h"
#include "ffmpeg/usr/local/include/libavformat/avformat.h"
#include "ffmpeg/usr/local/include/libavutil/avutil.h"
#include "ffmpeg/usr/local/include/libavutil/opt.h"
#include "ffmpeg/usr/local/include/libswresample/swresample.h"

int resample(AVFormatContext *format_ctx, int dst_rate, uint8_t *resampled_data) {
	AVCodecContext *codec_ctx = NULL;
	AVCodec *codec = NULL;
	AVPacket packet;
	AVFrame *frame = NULL;
	int stream_index;
	int ret;

	stream_index = av_find_best_stream(format_ctx, AVMEDIA_TYPE_AUDIO, -1, -1, &codec, 0);
	codec_ctx = avcodec_alloc_context3(codec);
	avcodec_parameters_to_context(codec_ctx, format_ctx->streams[stream_index]->codecpar);
	ret = avcodec_open2(codec_ctx, codec, NULL);
	SwrContext *resampler_ctx = swr_alloc_set_opts(NULL,
												   format_ctx->streams[0]->codecpar->channel_layout, format_ctx->streams[0]->codecpar->format, dst_rate,
												   format_ctx->streams[0]->codecpar->channel_layout, format_ctx->streams[0]->codecpar->format, codec_ctx->sample_rate,
												   0, NULL);
	swr_init(resampler_ctx);
	frame = av_frame_alloc();

	long max_dst_nb_samples = av_rescale_rnd(codec_ctx->frame_size, dst_rate, codec_ctx->sample_rate, AV_ROUND_UP);
	int max_dst_buf_size = av_samples_get_buffer_size(NULL, codec_ctx->channels, max_dst_nb_samples, format_ctx->streams[0]->codecpar->format, 1);
	resampled_data = av_malloc(max_dst_buf_size);

	while (av_read_frame(format_ctx, &packet) >= 0) {
		if (packet.stream_index == stream_index) {
			ret = avcodec_send_packet(codec_ctx, &packet);
			while (ret >= 0) {
				ret = avcodec_receive_frame(codec_ctx, frame);
				int dst_nb_samples = av_rescale_rnd(swr_get_delay(resampler_ctx, codec_ctx->sample_rate) + frame->nb_samples, 44100, codec_ctx->sample_rate, AV_ROUND_UP);
				if (dst_nb_samples > max_dst_nb_samples) {
					av_freep(&resampled_data);
					max_dst_nb_samples = dst_nb_samples;
					max_dst_buf_size = av_samples_get_buffer_size(NULL, codec_ctx->channels, max_dst_nb_samples, format_ctx->streams[0]->codecpar->format, 1);
					resampled_data = av_malloc(max_dst_buf_size);
					if (!resampled_data) {
						printf("Error allocating buffer for resampled audio\n");
						return 1;
					}
				}

				ret = swr_convert(resampler_ctx, &resampled_data,
								  dst_nb_samples,
								  (const uint8_t **)frame->data, frame->nb_samples);
				if (ret < 0) {
					printf("Error resampling frame: %d\n", ret);
					break;
				}

			}
		}

		av_packet_unref(&packet);
	}

	avformat_close_input(&format_ctx);
	avcodec_free_context(&codec_ctx);
	av_frame_free(&frame);
	swr_free(&resampler_ctx);
	//av_free(resampled_data);

	return 0;
}