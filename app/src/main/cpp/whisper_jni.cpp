#include <jni.h>
#include <string>
#include <sstream>
#include <iomanip>
#include "whisper.h"

static std::string escape_json(const char *value) {
    std::string out;
    if (!value) return out;
    for (const unsigned char c : std::string(value)) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[7]; snprintf(buf, sizeof(buf), "\\u%04x", c); out += buf;
                } else out += static_cast<char>(c);
        }
    }
    return out;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moon_polydub_WhisperNative_nativeTranscribe(
        JNIEnv *env, jclass, jstring model_path, jfloatArray pcm, jint threads) {
    const char *path = env->GetStringUTFChars(model_path, nullptr);
    whisper_context_params context_params = whisper_context_default_params();
    context_params.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(path, context_params);
    env->ReleaseStringUTFChars(model_path, path);
    if (!ctx) {
        env->ThrowNew(env->FindClass("java/io/IOException"), "Không mở được model Whisper");
        return nullptr;
    }

    const jsize length = env->GetArrayLength(pcm);
    jfloat *samples = env->GetFloatArrayElements(pcm, nullptr);
    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.print_progress = false;
    params.print_realtime = false;
    params.print_timestamps = false;
    params.no_context = true;
    params.single_segment = false;
    params.translate = false;
    params.language = nullptr;
    params.detect_language = true;
    params.n_threads = threads > 0 ? threads : 4;

    const int rc = whisper_full(ctx, params, samples, length);
    env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);
    if (rc != 0) {
        whisper_free(ctx);
        env->ThrowNew(env->FindClass("java/io/IOException"), "Whisper không thể nhận dạng audio");
        return nullptr;
    }

    const int language_id = whisper_full_lang_id(ctx);
    const char *language = whisper_lang_str(language_id);
    std::ostringstream json;
    json << "{\"language\":\"" << escape_json(language) << "\",\"segments\":[";
    const int count = whisper_full_n_segments(ctx);
    for (int i = 0; i < count; ++i) {
        if (i) json << ',';
        json << "{\"start\":" << std::fixed << std::setprecision(2)
             << whisper_full_get_segment_t0(ctx, i) / 100.0
             << ",\"end\":" << whisper_full_get_segment_t1(ctx, i) / 100.0
             << ",\"text\":\"" << escape_json(whisper_full_get_segment_text(ctx, i)) << "\"}";
    }
    json << "]}";
    whisper_free(ctx);
    return env->NewStringUTF(json.str().c_str());
}
