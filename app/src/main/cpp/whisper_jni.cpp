// JNI runner for whisper.cpp (pinned to release tag v1.8.3).
// Compiled inside isolated libthedialer_whisper.so (-Wl,--exclude-libs,ALL)
// so internal ggml symbols never collide with libthedialer_llama.so.
#include <jni.h>
#include <android/log.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>
#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <sstream>
#include <string>
#include <vector>
#include "whisper.h"

#define WTAG "TheDialerWhisper"
#define WLOGE(...) __android_log_print(ANDROID_LOG_ERROR, WTAG, __VA_ARGS__)

namespace {

constexpr off_t MIN_GGML_BYTES = 1024L * 1024L;  // 1 MB sanity threshold

std::mutex g_whisper_mutex;
whisper_context* g_whisper_ctx = nullptr;
std::string g_loaded_path;
std::atomic<bool> g_whisper_cancel{false};

bool whisperAbortCallback(void*) {
    return g_whisper_cancel.load(std::memory_order_relaxed);
}

std::string jstringToStdString(JNIEnv* env, jstring s) {
    if (!s) return {};
    const char* chars = env->GetStringUTFChars(s, nullptr);
    if (!chars) return {};
    std::string out(chars);
    env->ReleaseStringUTFChars(s, chars);
    return out;
}

bool validateGgmlWhisperFile(const std::string& path, std::string& outError) {
    int fd = open(path.c_str(), O_RDONLY | O_CLOEXEC);
    if (fd < 0) {
        outError = "!ERR Cannot open GGML Whisper model file";
        return false;
    }
    struct stat st {};
    if (fstat(fd, &st) != 0 || st.st_size < MIN_GGML_BYTES) {
        close(fd);
        outError = "!ERR Corrupt or incomplete GGML file (size < 1 MB)";
        return false;
    }
    uint32_t magic = 0;
    ssize_t n = read(fd, &magic, sizeof(magic));
    close(fd);
    // Whisper GGML magic values: 0x67676d6c ('ggml'), 0x67676d66 ('ggmf'), 0x67676a74 ('ggjt')
    if (n != sizeof(magic) || (magic != 0x67676d6cU && magic != 0x67676d66U && magic != 0x67676a74U)) {
        outError = "!ERR Invalid GGML magic header (not a Whisper GGML model)";
        return false;
    }
    return true;
}

void freeWhisperLocked() {
    if (g_whisper_ctx) {
        whisper_free(g_whisper_ctx);
        g_whisper_ctx = nullptr;
    }
    g_loaded_path.clear();
}

std::string jsonEscape(const std::string& src) {
    std::string out;
    out.reserve(src.size() + 16);
    for (unsigned char c : src) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c >= 0x20) out.push_back(static_cast<char>(c));
                break;
        }
    }
    return out;
}

}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_WhisperCppNative_loadModel(
    JNIEnv* env,
    jobject /* thiz */,
    jstring path
) {
    std::string pathStr = jstringToStdString(env, path);
    if (pathStr.empty()) {
        return env->NewStringUTF("!ERR Empty Whisper model path");
    }

    std::string err;
    if (!validateGgmlWhisperFile(pathStr, err)) {
        return env->NewStringUTF(err.c_str());
    }

    std::lock_guard<std::mutex> lock(g_whisper_mutex);
    if (g_whisper_ctx && g_loaded_path == pathStr) {
        return env->NewStringUTF("");
    }

    freeWhisperLocked();

    whisper_context_params cparams = whisper_context_default_params();
    cparams.use_gpu = false;
    cparams.flash_attn = false;

    g_whisper_ctx = whisper_init_from_file_with_params(pathStr.c_str(), cparams);
    if (!g_whisper_ctx) {
        WLOGE("whisper_init_from_file_with_params failed for %s", pathStr.c_str());
        return env->NewStringUTF("!ERR Failed to initialize Whisper context");
    }
    g_loaded_path = pathStr;
    return env->NewStringUTF("");
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_WhisperCppNative_transcribePcm(
    JNIEnv* env,
    jobject /* thiz */,
    jfloatArray pcm16k,
    jstring languageHint,
    jint nThreads
) {
    if (!pcm16k) {
        return env->NewStringUTF("!ERR Empty PCM buffer");
    }
    jsize len = env->GetArrayLength(pcm16k);
    if (len < 1600) {
        return env->NewStringUTF("!ERR Audio clip too short");
    }

    std::vector<float> samples(static_cast<size_t>(len));
    env->GetFloatArrayRegion(pcm16k, 0, len, samples.data());

    std::string lang = jstringToStdString(env, languageHint);
    if (lang.empty()) lang = "auto";

    g_whisper_cancel.store(false, std::memory_order_relaxed);

    std::lock_guard<std::mutex> lock(g_whisper_mutex);
    if (!g_whisper_ctx) {
        return env->NewStringUTF("!ERR Whisper model not loaded");
    }

    whisper_full_params wparams = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    wparams.n_threads = std::max(1, std::min(static_cast<int>(nThreads), 6));
    wparams.translate = false;
    wparams.no_context = true;
    wparams.no_timestamps = false;
    wparams.single_segment = false;
    wparams.print_special = false;
    wparams.print_progress = false;
    wparams.print_realtime = false;
    wparams.print_timestamps = false;
    wparams.suppress_blank = true;
    wparams.suppress_nst = true;
    wparams.temperature = 0.0f;
    wparams.language = lang.c_str();
    wparams.abort_callback = whisperAbortCallback;
    wparams.abort_callback_user_data = nullptr;

    int rc = whisper_full(g_whisper_ctx, wparams, samples.data(), static_cast<int>(samples.size()));
    if (rc != 0) {
        if (g_whisper_cancel.load(std::memory_order_relaxed)) {
            return env->NewStringUTF("!ERR Cancelled");
        }
        return env->NewStringUTF("!ERR Whisper transcription failed");
    }

    const int nSeg = whisper_full_n_segments(g_whisper_ctx);
    std::string fullText;
    double probSum = 0.0;
    int probCount = 0;
    float maxNoSpeech = 0.0f;

    std::ostringstream segJson;
    segJson << "[";
    bool firstSeg = true;

    for (int i = 0; i < nSeg; ++i) {
        const char* rawSegText = whisper_full_get_segment_text(g_whisper_ctx, i);
        std::string segText = rawSegText ? std::string(rawSegText) : std::string();
        int64_t t0Ms = whisper_full_get_segment_t0(g_whisper_ctx, i) * 10;
        int64_t t1Ms = whisper_full_get_segment_t1(g_whisper_ctx, i) * 10;
        float noSpeech = whisper_full_get_segment_no_speech_prob(g_whisper_ctx, i);
        if (noSpeech > maxNoSpeech) maxNoSpeech = noSpeech;

        const int nTok = whisper_full_n_tokens(g_whisper_ctx, i);
        for (int t = 0; t < nTok; ++t) {
            float p = whisper_full_get_token_p(g_whisper_ctx, i, t);
            if (p > 0.0f && p <= 1.0f) {
                probSum += static_cast<double>(p);
                probCount++;
            }
        }

        if (!segText.empty()) {
            if (!fullText.empty() && fullText.back() != ' ' && segText.front() != ' ') {
                fullText.push_back(' ');
            }
            fullText += segText;

            if (!firstSeg) segJson << ",";
            firstSeg = false;
            segJson << "{\"t0\":" << t0Ms
                    << ",\"t1\":" << t1Ms
                    << ",\"text\":\"" << jsonEscape(segText) << "\"}";
        }
    }
    segJson << "]";

    double avgConf = (probCount > 0) ? (probSum / static_cast<double>(probCount)) : 0.0;

    std::ostringstream out;
    out << "{\"text\":\"" << jsonEscape(fullText)
        << "\",\"confidence\":" << avgConf
        << ",\"noSpeechProb\":" << maxNoSpeech
        << ",\"segments\":" << segJson.str() << "}";
    std::string finalOut = out.str();
    return env->NewStringUTF(finalOut.c_str());
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_WhisperCppNative_unloadModel(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    g_whisper_cancel.store(true, std::memory_order_relaxed);
    std::lock_guard<std::mutex> lock(g_whisper_mutex);
    freeWhisperLocked();
}

JNIEXPORT jboolean JNICALL
Java_com_modiprincekr_thedialer_ai_WhisperCppNative_isLoaded(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_whisper_mutex);
    return g_whisper_ctx != nullptr ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_WhisperCppNative_cancelTranscription(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    g_whisper_cancel.store(true, std::memory_order_relaxed);
}

}  // extern "C"
