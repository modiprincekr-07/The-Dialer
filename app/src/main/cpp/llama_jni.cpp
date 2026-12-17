// JNI runner for llama.cpp (pinned to release tag b13408).
// Uses non-deprecated llama_batch_ext_* + llama_process(..., LLAMA_PROCESS_TYPE_DECODE, ...)
// and llama_memory_clear(llama_get_memory(ctx), true) verified directly against b13408 llama.h.
#include <jni.h>
#include <android/log.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>
#include <algorithm>
#include <atomic>
#include <chrono>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>
#include "llama.h"

#define TAG "TheDialerLlama"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

constexpr off_t MIN_GGUF_BYTES = 1024L * 1024L;  // 1 MB minimum GGUF sanity threshold

std::mutex g_llama_mutex;
llama_model* g_model = nullptr;
llama_context* g_ctx = nullptr;
bool g_backend_initialized = false;
std::atomic<bool> g_cancel_requested{false};
std::atomic<int64_t> g_last_ttft_ms{0};
std::atomic<float> g_last_tps{0.0f};

bool abortCallback(void*) {
    return g_cancel_requested.load(std::memory_order_relaxed);
}

std::string jstringToStdString(JNIEnv* env, jstring s) {
    if (!s) return {};
    const char* chars = env->GetStringUTFChars(s, nullptr);
    if (!chars) return {};
    std::string out(chars);
    env->ReleaseStringUTFChars(s, chars);
    return out;
}

bool validateGgufHeader(const std::string& path, std::string& outError) {
    int fd = open(path.c_str(), O_RDONLY | O_CLOEXEC);
    if (fd < 0) {
        outError = "!ERR Cannot open GGUF model file";
        return false;
    }
    struct stat st {};
    if (fstat(fd, &st) != 0 || st.st_size < MIN_GGUF_BYTES) {
        close(fd);
        outError = "!ERR Corrupt or incomplete GGUF file (size < 1 MB)";
        return false;
    }
    char magic[4] = {0, 0, 0, 0};
    ssize_t n = read(fd, magic, 4);
    close(fd);
    if (n != 4 || std::memcmp(magic, "GGUF", 4) != 0) {
        outError = "!ERR Invalid GGUF header (not a valid GGUF model)";
        return false;
    }
    return true;
}

void freeModelAndContextLocked() {
    if (g_ctx) {
        llama_free(g_ctx);
        g_ctx = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
}

// Computes the longest prefix of `bytes` whose trailing bytes are NOT a truncated UTF-8
// codepoint and NOT a 4-byte supplementary codepoint (safe for JNI NewStringUTF).
size_t utf8SafePrefixLength(const std::string& bytes) {
    size_t i = 0;
    const size_t n = bytes.size();
    while (i < n) {
        unsigned char c = static_cast<unsigned char>(bytes[i]);
        size_t seqLen = 0;
        if (c <= 0x7F) {
            seqLen = 1;
        } else if ((c & 0xE0) == 0xC0) {
            seqLen = 2;
        } else if ((c & 0xF0) == 0xE0) {
            seqLen = 3;
        } else if ((c & 0xF8) == 0xF0) {
            seqLen = 4;
        } else {
            // Invalid leading/continuation byte: advance 1 byte so loop always makes progress.
            i += 1;
            continue;
        }
        if (i + seqLen > n) {
            // Truncated multibyte sequence at the end: hold back until next token arrives.
            return i;
        }
        i += seqLen;
    }
    return n;
}

// Replaces invalid UTF-8 bytes and strips 4-byte UTF-8 emojis ONLY if needed?
// Wait: Standard JNI NewStringUTF expects Modified UTF-8 (no interior NUL 0x00 and no raw
// 4-byte UTF-8 > U+FFFF unless surrogate-encoded, otherwise Android CheckJNI aborts!).
// Converting valid UTF-8 to Java Modified UTF-8 via NewStringUTF-safe sanitization prevents
// CheckJNI crashes on emoji / Devanagari / non-BMP characters!
std::string sanitizeForModifiedUtf8(const std::string& utf8) {
    std::string out;
    out.reserve(utf8.size());
    size_t i = 0;
    const size_t n = utf8.size();
    while (i < n) {
        unsigned char c = static_cast<unsigned char>(utf8[i]);
        if (c == 0x00) {
            i += 1;
        } else if (c <= 0x7F) {
            out.push_back(static_cast<char>(c));
            i += 1;
        } else if ((c & 0xE0) == 0xC0 && i + 1 < n &&
                   (static_cast<unsigned char>(utf8[i + 1]) & 0xC0) == 0x80) {
            out.push_back(utf8[i]);
            out.push_back(utf8[i + 1]);
            i += 2;
        } else if ((c & 0xF0) == 0xE0 && i + 2 < n &&
                   (static_cast<unsigned char>(utf8[i + 1]) & 0xC0) == 0x80 &&
                   (static_cast<unsigned char>(utf8[i + 2]) & 0xC0) == 0x80) {
            out.push_back(utf8[i]);
            out.push_back(utf8[i + 1]);
            out.push_back(utf8[i + 2]);
            i += 3;
        } else if ((c & 0xF8) == 0xF0 && i + 3 < n &&
                   (static_cast<unsigned char>(utf8[i + 1]) & 0xC0) == 0x80 &&
                   (static_cast<unsigned char>(utf8[i + 2]) & 0xC0) == 0x80 &&
                   (static_cast<unsigned char>(utf8[i + 3]) & 0xC0) == 0x80) {
            // Convert 4-byte UTF-8 to 6-byte CESU-8 / Modified UTF-8 surrogate pair for JNI safety.
            uint32_t cp = ((c & 0x07u) << 18) |
                          ((static_cast<unsigned char>(utf8[i + 1]) & 0x3Fu) << 12) |
                          ((static_cast<unsigned char>(utf8[i + 2]) & 0x3Fu) << 6) |
                          (static_cast<unsigned char>(utf8[i + 3]) & 0x3Fu);
            cp -= 0x10000u;
            uint16_t hi = static_cast<uint16_t>(0xD800u + ((cp >> 10) & 0x3FFu));
            uint16_t lo = static_cast<uint16_t>(0xDC00u + (cp & 0x3FFu));
            auto appendMutf8 = [&](uint16_t u) {
                out.push_back(static_cast<char>(0xE0u | ((u >> 12) & 0x0Fu)));
                out.push_back(static_cast<char>(0x80u | ((u >> 6) & 0x3Fu)));
                out.push_back(static_cast<char>(0x80u | (u & 0x3Fu)));
            };
            appendMutf8(hi);
            appendMutf8(lo);
            i += 4;
        } else {
            out.push_back(' ');
            i += 1;
        }
    }
    return out;
}

size_t findStopSequence(const std::string& text) {
    static const char* STOPS[] = {
        "<|im_end|>",
        "<|endoftext|>",
        "<|eot_id|>",
        "<|im_start|>"
    };
    size_t earliest = std::string::npos;
    for (const char* stop : STOPS) {
        size_t pos = text.find(stop);
        if (pos != std::string::npos && (earliest == std::string::npos || pos < earliest)) {
            earliest = pos;
        }
    }
    return earliest;
}

// Holds back trailing '<' or partial stop-tag prefix so partial tags never stream to UI.
size_t safeEmitLengthAvoidingPartialTag(const std::string& buf) {
    size_t utf8Len = utf8SafePrefixLength(buf);
    if (utf8Len == 0) return 0;
    size_t lt = buf.rfind('<', utf8Len - 1);
    if (lt != std::string::npos && (utf8Len - lt) < 16) {
        return lt;
    }
    return utf8Len;
}

}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_loadModel(
    JNIEnv* env, jobject, jstring path, jint nCtx, jint nBatch, jint nThreads
) {
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    std::string pathStr = jstringToStdString(env, path);
    std::string errMsg;
    if (!validateGgufHeader(pathStr, errMsg)) {
        return env->NewStringUTF(errMsg.c_str());
    }

    g_cancel_requested.store(false);
    freeModelAndContextLocked();

    if (!g_backend_initialized) {
        llama_backend_init();
        g_backend_initialized = true;
    }

    llama_model_params mparams = llama_model_default_params();
    mparams.n_gpu_layers = 0;
    mparams.load_mode = LLAMA_LOAD_MODE_MMAP;

    g_model = llama_model_load_from_file(pathStr.c_str(), mparams);
    if (!g_model) {
        LOGE("llama_model_load_from_file failed for %s", pathStr.c_str());
        return env->NewStringUTF("!ERR Failed to load GGUF model weights");
    }

    const int32_t effCtx = nCtx > 0 ? nCtx : 2048;
    const int32_t effBatch = std::min(effCtx, nBatch > 0 ? nBatch : 256);
    const int32_t effThreads = nThreads > 0 ? nThreads : 4;

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(effCtx);
    cparams.n_batch = static_cast<uint32_t>(effBatch);
    cparams.n_ubatch = static_cast<uint32_t>(effBatch);
    cparams.n_threads = effThreads;
    cparams.n_threads_batch = effThreads;
    cparams.no_perf = true;

    g_ctx = llama_init_from_model(g_model, cparams);
    if (!g_ctx) {
        freeModelAndContextLocked();
        LOGE("llama_init_from_model failed");
        return env->NewStringUTF("!ERR Failed to create llama context");
    }

    llama_set_abort_callback(g_ctx, abortCallback, nullptr);
    return env->NewStringUTF("");
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_resetKvCache(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    if (g_ctx) {
        llama_memory_t mem = llama_get_memory(g_ctx);
        if (mem) {
            llama_memory_clear(mem, true);
        }
    }
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_unloadModel(JNIEnv*, jobject) {
    g_cancel_requested.store(true);
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    freeModelAndContextLocked();
    if (g_backend_initialized) {
        llama_backend_free();
        g_backend_initialized = false;
    }
    g_cancel_requested.store(false);
}

JNIEXPORT void JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_cancelGeneration(JNIEnv*, jobject) {
    g_cancel_requested.store(true, std::memory_order_relaxed);
}

JNIEXPORT jboolean JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_isLoaded(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    return (g_model != nullptr && g_ctx != nullptr) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_lastTtftMs(JNIEnv*, jobject) {
    return static_cast<jlong>(g_last_ttft_ms.load(std::memory_order_relaxed));
}

JNIEXPORT jfloat JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_lastTokensPerSec(JNIEnv*, jobject) {
    return static_cast<jfloat>(g_last_tps.load(std::memory_order_relaxed));
}

JNIEXPORT jstring JNICALL
Java_com_modiprincekr_thedialer_ai_LlamaCppNative_generateTurn(
    JNIEnv* env, jobject, jstring prompt, jint maxTokens, jfloat temperature, jfloat topP, jobject callback
) {
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    if (!g_model || !g_ctx) {
        return env->NewStringUTF("!ERR Model is not loaded");
    }

    g_cancel_requested.store(false);
    g_last_ttft_ms.store(0);
    g_last_tps.store(0.0f);

    std::string promptStr = jstringToStdString(env, prompt);
    if (promptStr.empty()) {
        return env->NewStringUTF("!ERR Empty prompt");
    }

    jmethodID onTokenMethod = nullptr;
    if (callback != nullptr) {
        jclass cbClass = env->GetObjectClass(callback);
        if (cbClass) {
            onTokenMethod = env->GetMethodID(cbClass, "onToken", "(Ljava/lang/String;)V");
            env->DeleteLocalRef(cbClass);
        }
    }

    auto emitChunk = [&](const std::string& chunk) {
        if (chunk.empty() || !callback || !onTokenMethod) return;
        std::string safe = sanitizeForModifiedUtf8(chunk);
        if (safe.empty()) return;
        if (env->PushLocalFrame(8) == JNI_OK) {
            jstring jChunk = env->NewStringUTF(safe.c_str());
            if (jChunk) {
                env->CallVoidMethod(callback, onTokenMethod, jChunk);
                if (env->ExceptionCheck()) {
                    env->ExceptionClear();
                }
            }
            env->PopLocalFrame(nullptr);
        }
    };

    // Reset KV cache cleanly for the new inference step while preserving mapped weights.
    if (llama_memory_t mem = llama_get_memory(g_ctx)) {
        llama_memory_clear(mem, true);
    }

    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    if (!vocab) {
        return env->NewStringUTF("!ERR Vocabulary unavailable");
    }

    int32_t n_prompt = -llama_tokenize(
        vocab, promptStr.c_str(), static_cast<int32_t>(promptStr.size()), nullptr, 0, true, true
    );
    if (n_prompt <= 0) {
        return env->NewStringUTF("!ERR Failed to tokenize prompt");
    }

    std::vector<llama_token> prompt_tokens(static_cast<size_t>(n_prompt));
    if (llama_tokenize(
            vocab, promptStr.c_str(), static_cast<int32_t>(promptStr.size()),
            prompt_tokens.data(), static_cast<int32_t>(prompt_tokens.size()), true, true
        ) < 0) {
        return env->NewStringUTF("!ERR Tokenization failed");
    }

    const uint32_t ctxSize = llama_n_ctx(g_ctx);
    const uint32_t batchCap = llama_n_batch(g_ctx);
    const int32_t maxPromptTokens = static_cast<int32_t>(ctxSize > 64 ? ctxSize - 32 : ctxSize);
    if (static_cast<int32_t>(prompt_tokens.size()) > maxPromptTokens && maxPromptTokens > 0) {
        // Keep the newest prompt tokens so instructions/user query stay intact inside context budget.
        size_t keep = static_cast<size_t>(maxPromptTokens);
        prompt_tokens.erase(prompt_tokens.begin(), prompt_tokens.end() - keep);
    }

    llama_batch_ext* batch = llama_batch_ext_init(g_ctx);
    if (!batch) {
        return env->NewStringUTF("!ERR Failed to allocate batch");
    }

    const auto startClock = std::chrono::steady_clock::now();
    llama_pos n_past = 0;

    for (size_t offset = 0; offset < prompt_tokens.size(); offset += batchCap) {
        if (g_cancel_requested.load(std::memory_order_relaxed)) {
            llama_batch_ext_free(batch);
            return env->NewStringUTF("");
        }
        llama_batch_ext_clear(batch);
        size_t chunkEnd = std::min(prompt_tokens.size(), offset + static_cast<size_t>(batchCap));
        for (size_t i = offset; i < chunkEnd; ++i) {
            int32_t idx = llama_batch_ext_add_token(batch, 0, prompt_tokens[i]);
            if (idx < 0) {
                llama_batch_ext_free(batch);
                return env->NewStringUTF("!ERR Batch capacity exceeded");
            }
            llama_pos pos = n_past++;
            llama_batch_ext_set_pos(batch, idx, &pos);
            llama_batch_ext_set_output_logits(batch, idx, (i + 1 == prompt_tokens.size()));
        }
        int32_t rc = llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, batch);
        if (rc != 0) {
            llama_batch_ext_free(batch);
            if (g_cancel_requested.load(std::memory_order_relaxed)) {
                return env->NewStringUTF("");
            }
            return env->NewStringUTF("!ERR Prompt decode failed");
        }
    }

    llama_sampler_chain_params sparams = llama_sampler_chain_default_params();
    llama_sampler* smpl = llama_sampler_chain_init(sparams);
    if (temperature <= 0.05f) {
        llama_sampler_chain_add(smpl, llama_sampler_init_greedy());
    } else {
        llama_sampler_chain_add(smpl, llama_sampler_init_top_k(40));
        llama_sampler_chain_add(smpl, llama_sampler_init_top_p(topP, 1));
        llama_sampler_chain_add(smpl, llama_sampler_init_temp(temperature));
        uint32_t seed = static_cast<uint32_t>(
            std::chrono::steady_clock::now().time_since_epoch().count()
        );
        llama_sampler_chain_add(smpl, llama_sampler_init_dist(seed));
    }

    const int32_t tokenBudget = std::min(
        maxTokens > 0 ? maxTokens : 96,
        static_cast<int32_t>(ctxSize) - static_cast<int32_t>(n_past)
    );

    std::string fullOutput;
    std::string pendingEmit;
    int32_t generatedCount = 0;
    bool recordedFirstToken = false;
    auto genStartClock = startClock;
    char pieceBuf[256];

    for (int32_t step = 0; step < tokenBudget; ++step) {
        if (g_cancel_requested.load(std::memory_order_relaxed)) {
            break;
        }

        llama_token nextToken = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, nextToken)) {
            break;
        }

        if (!recordedFirstToken) {
            recordedFirstToken = true;
            genStartClock = std::chrono::steady_clock::now();
            int64_t ttft = std::chrono::duration_cast<std::chrono::milliseconds>(
                genStartClock - startClock
            ).count();
            g_last_ttft_ms.store(std::max<int64_t>(1, ttft), std::memory_order_relaxed);
        }
        generatedCount++;

        int32_t pieceLen = llama_token_to_piece(
            vocab, nextToken, pieceBuf, static_cast<int32_t>(sizeof(pieceBuf)), 0, true
        );
        if (pieceLen < 0) {
            std::vector<char> bigBuf(static_cast<size_t>(-pieceLen) + 1);
            pieceLen = llama_token_to_piece(
                vocab, nextToken, bigBuf.data(), static_cast<int32_t>(bigBuf.size()), 0, true
            );
            if (pieceLen > 0) {
                fullOutput.append(bigBuf.data(), static_cast<size_t>(pieceLen));
                pendingEmit.append(bigBuf.data(), static_cast<size_t>(pieceLen));
            }
        } else if (pieceLen > 0) {
            fullOutput.append(pieceBuf, static_cast<size_t>(pieceLen));
            pendingEmit.append(pieceBuf, static_cast<size_t>(pieceLen));
        }

        size_t stopPos = findStopSequence(fullOutput);
        if (stopPos != std::string::npos) {
            fullOutput.resize(stopPos);
            size_t stopInPending = findStopSequence(pendingEmit);
            if (stopInPending != std::string::npos) {
                pendingEmit.resize(stopInPending);
            }
            size_t flushLen = utf8SafePrefixLength(pendingEmit);
            if (flushLen > 0) {
                emitChunk(pendingEmit.substr(0, flushLen));
                pendingEmit.clear();
            }
            break;
        }

        size_t emitLen = safeEmitLengthAvoidingPartialTag(pendingEmit);
        if (emitLen > 0) {
            emitChunk(pendingEmit.substr(0, emitLen));
            pendingEmit.erase(0, emitLen);
        }

        llama_batch_ext_clear(batch);
        int32_t idx = llama_batch_ext_add_token(batch, 0, nextToken);
        if (idx < 0) break;
        llama_pos pos = n_past++;
        llama_batch_ext_set_pos(batch, idx, &pos);
        llama_batch_ext_set_output_logits(batch, idx, true);
        if (llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
            break;
        }
    }

    if (!pendingEmit.empty()) {
        size_t stopInPending = findStopSequence(pendingEmit);
        if (stopInPending != std::string::npos) {
            pendingEmit.resize(stopInPending);
        }
        size_t flushLen = utf8SafePrefixLength(pendingEmit);
        if (flushLen > 0) {
            emitChunk(pendingEmit.substr(0, flushLen));
        }
    }

    auto endClock = std::chrono::steady_clock::now();
    int64_t decodeMs = std::chrono::duration_cast<std::chrono::milliseconds>(
        endClock - genStartClock
    ).count();
    if (generatedCount > 0) {
        float secs = std::max(0.05f, static_cast<float>(decodeMs) / 1000.0f);
        g_last_tps.store(static_cast<float>(generatedCount) / secs, std::memory_order_relaxed);
    }

    llama_sampler_free(smpl);
    llama_batch_ext_free(batch);

    std::string safeFinal = sanitizeForModifiedUtf8(fullOutput);
    return env->NewStringUTF(safeFinal.c_str());
}

}  // extern "C"
