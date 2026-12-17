// JNI bridge to Cactus v4 runtime (cactus.h). Serialized by CactusRuntimeBridge's mutex and
// guarded here with a local mutex.
//
// IMPORTANT ENGINE FACTS VERIFIED AGAINST cactus.h (v4.0.0) & libcactus.a:
// 1. `cactus_load(const unsigned char* cact, unsigned long long n)` strictly loads format-v2
//    `.cact` weight containers (`needle::Cact::load`) — it rejects raw `.gguf` and GGML `.bin`.
// 2. `cactus_init(system_prompt, tools_json, tool_index_path)` has NO C API parameters for nCtx,
//    nBatch, or thread count; context budget and runtime flags are fixed inside `libcactus.a`.
// 3. `cactus_h` provides `cactus_reset()` (clears active KV/session state) but no `cactus_unload()`.
//    `unload()` resets state, advises clean file pages `MADV_DONTNEED`, calls `munmap()` on all
//    entries in `g_maps`, and clears client tracking so subsequent loads never leak VM mappings.
#include <jni.h>
#include <android/log.h>
#include <fcntl.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <unistd.h>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>
#include "cactus.h"

#define TAG "TheDialerCactus"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

struct Mapping {
    void* addr = nullptr;
    size_t size = 0;
    std::string path;
};

std::mutex g_jni_mutex;
std::vector<Mapping> g_maps;
bool g_unloaded_by_client = false;

std::string str(JNIEnv* env, jstring s) {
    if (!s) return {};
    const char* c = env->GetStringUTFChars(s, nullptr);
    if (!c) return {};
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

const char* opt(const std::string& s) { return s.empty() ? nullptr : s.c_str(); }

void unmapAllLocked() {
    for (const auto& m : g_maps) {
        if (m.addr && m.addr != MAP_FAILED && m.size > 0) {
            madvise(m.addr, m.size, MADV_DONTNEED);
            munmap(m.addr, m.size);
        }
    }
    g_maps.clear();
}

jstring error(JNIEnv* env, const char* where) {
    const char* e = cactus_last_error();
    std::string msg = std::string("!ERR ") + where + ": " + (e && *e ? e : "unknown error");
    LOGE("%s", msg.c_str());
    return env->NewStringUTF(msg.c_str());
}

// Runs fn(buffer, capacity) and grows the buffer when the result does not fit.
template <typename F>
jstring withBuffer(JNIEnv* env, const char* where, F fn) {
    int cap = 64 * 1024;
    for (int attempt = 0; attempt < 4; ++attempt) {
        std::vector<char> buf(cap, 0);
        int n = fn(buf.data(), cap);
        if (n < 0) return error(env, where);
        size_t len = strnlen(buf.data(), (size_t) cap);
        if (len < (size_t) cap - 1) return env->NewStringUTF(buf.data());
        cap *= 2;
    }
    return env->NewStringUTF("!ERR output too large");
}

}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_load(JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string p = str(env, path);
    for (const auto& m : g_maps) {
        if (m.path == p && !g_unloaded_by_client) {
            return env->NewStringUTF("");
        }
    }

    int fd = open(p.c_str(), O_RDONLY | O_CLOEXEC);
    if (fd < 0) return env->NewStringUTF("!ERR cannot open model file");
    struct stat st {};
    if (fstat(fd, &st) != 0 || st.st_size <= 0) {
        close(fd);
        return env->NewStringUTF("!ERR empty model file");
    }

    // Read-only private mapping: allows MADV_DONTNEED + munmap reclamation without dirty pages.
    void* addr = mmap(nullptr, (size_t) st.st_size, PROT_READ, MAP_PRIVATE, fd, 0);
    close(fd);
    if (addr == MAP_FAILED) return env->NewStringUTF("!ERR cannot map model file");

    int rc = cactus_load(static_cast<const unsigned char*>(addr), (unsigned long long) st.st_size);
    if (rc < 0) {
        munmap(addr, (size_t) st.st_size);
        return error(env, "load");
    }

    g_maps.push_back({addr, (size_t) st.st_size, p});
    g_unloaded_by_client = false;
    return env->NewStringUTF("");
}

JNIEXPORT jint JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_unload(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    cactus_reset();
    unmapAllLocked();
    g_unloaded_by_client = true;
    return 0;
}

JNIEXPORT jint JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_mappedCount(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    return static_cast<jint>(g_maps.size());
}

JNIEXPORT jint JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_models(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    if (g_unloaded_by_client || g_maps.empty()) return 0;
    return cactus_models();
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_initSession(
    JNIEnv* env, jobject, jstring system, jstring toolsJson
) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string sys = str(env, system);
    std::string tools = str(env, toolsJson);
    if (cactus_init(opt(sys), opt(tools), nullptr) < 0) return error(env, "init");
    return env->NewStringUTF("");
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_completeTurn(
    JNIEnv* env, jobject, jstring input, jint maxTokens
) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string in = str(env, input);
    return withBuffer(env, "complete", [&](char* b, int c) {
        return cactus_complete(in.c_str(), nullptr, 0, maxTokens, b, c);
    });
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_complete(
    JNIEnv* env, jobject, jstring system, jstring toolsJson, jstring input, jint maxTokens
) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string sys = str(env, system);
    std::string tools = str(env, toolsJson);
    std::string in = str(env, input);
    if (cactus_init(opt(sys), opt(tools), nullptr) < 0) return error(env, "init");
    jstring out = withBuffer(env, "complete", [&](char* b, int c) {
        return cactus_complete(in.c_str(), nullptr, 0, maxTokens, b, c);
    });
    cactus_reset();
    return out;
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_transcribe(
    JNIEnv* env, jobject, jfloatArray pcm, jstring language, jstring keywords, jboolean wordTimestamps
) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string lang = str(env, language);
    std::string kw = str(env, keywords);
    jsize n = env->GetArrayLength(pcm);
    std::vector<float> samples(n);
    env->GetFloatArrayRegion(pcm, 0, n, samples.data());
    return withBuffer(env, "transcribe", [&](char* b, int c) {
        return cactus_transcribe(samples.data(), n, opt(lang), opt(kw), wordTimestamps ? 1 : 0, b, c);
    });
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_describe(
    JNIEnv* env, jobject, jbyteArray rgb, jint width, jint height, jstring options, jstring language
) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string o = str(env, options);
    std::string lang = str(env, language);
    jsize n = env->GetArrayLength(rgb);
    if (n != width * height * 3) return env->NewStringUTF("!ERR rgb buffer size mismatch");
    std::vector<unsigned char> px(n);
    env->GetByteArrayRegion(rgb, 0, n, reinterpret_cast<jbyte*>(px.data()));
    return withBuffer(env, "describe", [&](char* b, int c) {
        return cactus_describe(px.data(), width, height, opt(o), opt(lang), nullptr, b, c);
    });
}

JNIEXPORT jfloatArray JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_embed(JNIEnv* env, jobject, jstring input) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    std::string in = str(env, input);
    std::vector<float> out(4096);
    int n = cactus_embed(in.c_str(), nullptr, 0, out.data(), (int) out.size());
    if (n <= 0) return nullptr;
    if (n > (int) out.size()) n = (int) out.size();
    jfloatArray arr = env->NewFloatArray(n);
    env->SetFloatArrayRegion(arr, 0, n, out.data());
    return arr;
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_lastError(JNIEnv* env, jobject) {
    const char* e = cactus_last_error();
    return env->NewStringUTF(e ? e : "");
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_CactusNative_reset(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_jni_mutex);
    cactus_reset();
}

}  // extern "C"
