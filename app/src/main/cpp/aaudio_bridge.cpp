#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <unistd.h>
#include <algorithm>
#include <atomic>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <new>
#include <vector>

#define LOG_TAG "TIDO_AAUDIO"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

struct AAudioStream;
struct AAudioStreamBuilder;

using AAudioDataCb = int32_t (*)(AAudioStream*, void*, void*, int32_t);
using AAudioErrorCb = void (*)(AAudioStream*, void*, int32_t);

namespace {

constexpr int32_t kAAudioOk = 0;
constexpr int32_t kDirOutput = 0;
constexpr int32_t kFmtUnspecified = 0;
constexpr int32_t kFmtPcmI16 = 1;
constexpr int32_t kFmtPcmFloat = 2;
constexpr int32_t kSharingExclusive = 0;
constexpr int32_t kSharingShared = 1;
constexpr int32_t kPerfLowLatency = 12;
constexpr int32_t kCbContinue = 0;
constexpr int32_t kUsageMedia = 1;
constexpr int32_t kContentMusic = 2;

constexpr int32_t kStateOpen = 2;
constexpr int32_t kStateStarting = 3;
constexpr int32_t kStateStarted = 4;
constexpr int32_t kStatePausing = 5;
constexpr int32_t kStatePaused = 6;
constexpr int32_t kStateStopping = 9;
constexpr int32_t kStateStopped = 10;
constexpr int32_t kStateClosed = 12;
constexpr int32_t kStateDisconnected = 13;

constexpr int32_t kModeShared = 1;
constexpr int32_t kModeExclusive = 2;

struct AAudioApi {
    void* lib = nullptr;
    bool ok = false;
    int32_t (*createStreamBuilder)(AAudioStreamBuilder**) = nullptr;
    int32_t (*deleteBuilder)(AAudioStreamBuilder*) = nullptr;
    void (*setDirection)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setSharingMode)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setPerfMode)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setChannelCount)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setSampleRate)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setFormat)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setUsage)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setContentType)(AAudioStreamBuilder*, int32_t) = nullptr;
    void (*setDataCallback)(AAudioStreamBuilder*, AAudioDataCb, void*) = nullptr;
    void (*setErrorCallback)(AAudioStreamBuilder*, AAudioErrorCb, void*) = nullptr;
    int32_t (*openStream)(AAudioStreamBuilder*, AAudioStream**) = nullptr;
    int32_t (*closeStream)(AAudioStream*) = nullptr;
    int32_t (*requestStart)(AAudioStream*) = nullptr;
    int32_t (*requestPause)(AAudioStream*) = nullptr;
    int32_t (*requestStop)(AAudioStream*) = nullptr;
    int32_t (*waitForStateChange)(AAudioStream*, int32_t, int32_t*, int64_t) = nullptr;
    int32_t (*getSampleRate)(AAudioStream*) = nullptr;
    int32_t (*getChannelCount)(AAudioStream*) = nullptr;
    int32_t (*getFormat)(AAudioStream*) = nullptr;
    int32_t (*getSharingMode)(AAudioStream*) = nullptr;
    int32_t (*getPerfMode)(AAudioStream*) = nullptr;
    int32_t (*getFramesPerBurst)(AAudioStream*) = nullptr;
    int32_t (*getBufferCapacity)(AAudioStream*) = nullptr;
    int32_t (*getBufferSize)(AAudioStream*) = nullptr;
    int32_t (*setBufferSize)(AAudioStream*, int32_t) = nullptr;
    int64_t (*getFramesRead)(AAudioStream*) = nullptr;
    int64_t (*getFramesWritten)(AAudioStream*) = nullptr;
    int32_t (*getState)(AAudioStream*) = nullptr;
    int32_t (*getXRunCount)(AAudioStream*) = nullptr;
};

AAudioApi gApi;
std::mutex gApiInitMtx;
std::atomic<int32_t> gLastErr{0};

template <typename T>
void loadSym(void* lib, const char* name, T& out) {
    out = reinterpret_cast<T>(dlsym(lib, name));
}

bool ensureApi() {
    std::lock_guard<std::mutex> lock(gApiInitMtx);
    if (gApi.lib != nullptr) return gApi.ok;
    void* lib = dlopen("libaaudio.so", RTLD_NOW);
    if (!lib) {
        LOGW("dlopen libaaudio.so gagal: %s", dlerror());
        gApi.ok = false;
        return false;
    }
    gApi.lib = lib;
    loadSym(lib, "AAudio_createStreamBuilder", gApi.createStreamBuilder);
    loadSym(lib, "AAudioStreamBuilder_delete", gApi.deleteBuilder);
    loadSym(lib, "AAudioStreamBuilder_setDirection", gApi.setDirection);
    loadSym(lib, "AAudioStreamBuilder_setSharingMode", gApi.setSharingMode);
    loadSym(lib, "AAudioStreamBuilder_setPerformanceMode", gApi.setPerfMode);
    loadSym(lib, "AAudioStreamBuilder_setChannelCount", gApi.setChannelCount);
    loadSym(lib, "AAudioStreamBuilder_setSampleRate", gApi.setSampleRate);
    loadSym(lib, "AAudioStreamBuilder_setFormat", gApi.setFormat);
    loadSym(lib, "AAudioStreamBuilder_setUsage", gApi.setUsage);
    loadSym(lib, "AAudioStreamBuilder_setContentType", gApi.setContentType);
    loadSym(lib, "AAudioStreamBuilder_setDataCallback", gApi.setDataCallback);
    loadSym(lib, "AAudioStreamBuilder_setErrorCallback", gApi.setErrorCallback);
    loadSym(lib, "AAudioStreamBuilder_openStream", gApi.openStream);
    loadSym(lib, "AAudioStream_close", gApi.closeStream);
    loadSym(lib, "AAudioStream_requestStart", gApi.requestStart);
    loadSym(lib, "AAudioStream_requestPause", gApi.requestPause);
    loadSym(lib, "AAudioStream_requestStop", gApi.requestStop);
    loadSym(lib, "AAudioStream_waitForStateChange", gApi.waitForStateChange);
    loadSym(lib, "AAudioStream_getSampleRate", gApi.getSampleRate);
    loadSym(lib, "AAudioStream_getChannelCount", gApi.getChannelCount);
    loadSym(lib, "AAudioStream_getFormat", gApi.getFormat);
    loadSym(lib, "AAudioStream_getSharingMode", gApi.getSharingMode);
    loadSym(lib, "AAudioStream_getPerformanceMode", gApi.getPerfMode);
    loadSym(lib, "AAudioStream_getFramesPerBurst", gApi.getFramesPerBurst);
    loadSym(lib, "AAudioStream_getBufferCapacityInFrames", gApi.getBufferCapacity);
    loadSym(lib, "AAudioStream_getBufferSizeInFrames", gApi.getBufferSize);
    loadSym(lib, "AAudioStream_setBufferSizeInFrames", gApi.setBufferSize);
    loadSym(lib, "AAudioStream_getFramesRead", gApi.getFramesRead);
    loadSym(lib, "AAudioStream_getFramesWritten", gApi.getFramesWritten);
    loadSym(lib, "AAudioStream_getState", gApi.getState);
    loadSym(lib, "AAudioStream_getXRunCount", gApi.getXRunCount);

    gApi.ok = gApi.createStreamBuilder && gApi.deleteBuilder && gApi.setDirection &&
        gApi.setSharingMode && gApi.setPerfMode && gApi.setChannelCount &&
        gApi.setSampleRate && gApi.setFormat && gApi.setDataCallback &&
        gApi.setErrorCallback && gApi.openStream && gApi.closeStream &&
        gApi.requestStart && gApi.requestPause && gApi.requestStop &&
        gApi.getSampleRate && gApi.getChannelCount && gApi.getFormat &&
        gApi.getSharingMode && gApi.getPerfMode && gApi.getState;
    return gApi.ok;
}

uint32_t nextPow2(uint32_t v) {
    uint32_t p = 1;
    while (p < v && p < (1u << 20)) p <<= 1;
    return p;
}

inline float hermite4(float y0, float y1, float y2, float y3, float t) {
    const float c0 = y1;
    const float c1 = 0.5f * (y2 - y0);
    const float c2 = y0 - 2.5f * y1 + 2.0f * y2 - 0.5f * y3;
    const float c3 = 0.5f * (y3 - y0) + 1.5f * (y1 - y2);
    return ((c3 * t + c2) * t + c1) * t + c0;
}

void waitForSettled(AAudioStream* stream, int64_t timeoutNs, bool allowPaused) {
    if (!stream || !gApi.getState) return;
    auto isDone = [allowPaused](int32_t st) {
        if (st == kStateStopped || st == kStateClosed || st == kStateDisconnected || st == kStateOpen) return true;
        return allowPaused && st == kStatePaused;
    };
    int32_t cur = gApi.getState(stream);
    if (isDone(cur)) return;
    if (!gApi.waitForStateChange) {
        usleep(static_cast<useconds_t>(std::min<int64_t>(timeoutNs / 1000LL, 25000LL)));
        return;
    }
    const auto deadline = std::chrono::steady_clock::now() + std::chrono::nanoseconds(timeoutNs);
    for (int iter = 0; iter < 8; ++iter) {
        const auto now = std::chrono::steady_clock::now();
        if (now >= deadline) break;
        const int64_t rem = std::chrono::duration_cast<std::chrono::nanoseconds>(deadline - now).count();
        int32_t next = cur;
        const int32_t rc = gApi.waitForStateChange(stream, cur, &next, rem);
        if (rc != kAAudioOk || isDone(next)) break;
        cur = next;
    }
}

struct Session {
    std::mutex apiMtx;
    AAudioStream* stream = nullptr;
    int32_t inRate = 48000;
    int32_t inCh = 2;
    int32_t outRate = 48000;
    int32_t outCh = 2;
    int32_t outFmt = kFmtPcmI16;
    int32_t sharing = kSharingShared;
    int32_t perf = kPerfLowLatency;
    int32_t bufSize = 0;

    std::vector<float> ring;
    uint32_t ringFrames = 0;
    uint32_t ringMask = 0;
    std::atomic<uint64_t> writePos{0};
    std::atomic<uint64_t> readPos{0};

    std::atomic<float> volume{1.0f};
    std::atomic<bool> disconnected{false};
    std::atomic<bool> flushReq{false};
    std::atomic<bool> flushAck{false};
    std::atomic<bool> muteReq{false};
    std::atomic<bool> muteAck{false};
    std::atomic<uint32_t> dspResetGen{0};
    std::atomic<int64_t> framesConsumed{0};

    // Audio callback thread only
    uint32_t seenResetGen = 0;
    float envGain = 0.0f;
    float envStepIn = 0.0026f;
    int32_t muteFrames = 144;
    bool mutingActive = false;
    int32_t muteRemain = 0;
    float lastOut[8] = {};

    double step = 1.0;
    double frac = 0.0;
    bool primed = false;
    bool useLpf = false;
    float b0 = 1.0f, b1 = 0.0f, b2 = 0.0f, a1 = 0.0f, a2 = 0.0f;
    float hist[8 * 4] = {};
    float z1[8] = {};
    float z2[8] = {};
    float scratch[8] = {};

    void resetDspLocal() {
        frac = 0.0;
        primed = false;
        envGain = 0.0f;
        mutingActive = false;
        muteRemain = 0;
        std::memset(lastOut, 0, sizeof(lastOut));
        std::memset(hist, 0, sizeof(hist));
        std::memset(z1, 0, sizeof(z1));
        std::memset(z2, 0, sizeof(z2));
    }

    void setupFilter() {
        step = static_cast<double>(inRate) / static_cast<double>(outRate);
        envStepIn = 1.0f / std::max(64.0f, static_cast<float>(outRate) * 0.008f);
        muteFrames = std::max<int32_t>(48, (outRate * 3) / 1000);
        if (inRate > outRate * 1.02) {
            useLpf = true;
            const double fc = std::min(0.45 * static_cast<double>(outRate), 20000.0);
            const double w = 2.0 * M_PI * fc / static_cast<double>(inRate);
            const double cs = std::cos(w);
            const double sn = std::sin(w);
            const double alpha = sn / (2.0 * 0.7071067811865476);
            const double a0 = 1.0 + alpha;
            b0 = static_cast<float>(((1.0 - cs) * 0.5) / a0);
            b1 = static_cast<float>((1.0 - cs) / a0);
            b2 = b0;
            a1 = static_cast<float>((-2.0 * cs) / a0);
            a2 = static_cast<float>((1.0 - alpha) / a0);
        } else {
            useLpf = false;
        }
    }

    bool popOneFiltered(uint64_t& r, uint64_t w, float* dst) {
        if (r >= w) return false;
        const uint32_t idx = static_cast<uint32_t>(r) & ringMask;
        const float* src = &ring[idx * static_cast<uint32_t>(inCh)];
        if (useLpf) {
            for (int c = 0; c < inCh; ++c) {
                const float x = src[c];
                const float y = b0 * x + z1[c];
                z1[c] = b1 * x - a1 * y + z2[c];
                z2[c] = b2 * x - a2 * y;
                dst[c] = y;
            }
        } else {
            for (int c = 0; c < inCh; ++c) dst[c] = src[c];
        }
        ++r;
        return true;
    }

    inline void writeOutFrame(void* audioData, int32_t frameIdx, const float* inFrame, float vol, float env) {
        const int base = frameIdx * outCh;
        const float g = vol * env;
        if (outFmt == kFmtPcmFloat) {
            float* out = static_cast<float*>(audioData) + base;
            for (int c = 0; c < outCh; ++c) {
                const int sc = (inCh == 1) ? 0 : std::min(c, inCh - 1);
                const float v = std::max(-1.0f, std::min(1.0f, inFrame[sc] * g));
                if (c < 8) lastOut[c] = v;
                out[c] = v;
            }
        } else {
            int16_t* out = static_cast<int16_t*>(audioData) + base;
            for (int c = 0; c < outCh; ++c) {
                const int sc = (inCh == 1) ? 0 : std::min(c, inCh - 1);
                const float v = std::max(-1.0f, std::min(1.0f, inFrame[sc] * g));
                if (c < 8) lastOut[c] = v;
                out[c] = static_cast<int16_t>(lrintf(v * 32767.0f));
            }
        }
    }

    inline void writeRawScaled(void* audioData, int32_t frameIdx, float scale) const {
        const int base = frameIdx * outCh;
        if (outFmt == kFmtPcmFloat) {
            float* out = static_cast<float*>(audioData) + base;
            for (int c = 0; c < outCh; ++c) {
                const float v = (c < 8 ? lastOut[c] : 0.0f) * scale;
                out[c] = std::max(-1.0f, std::min(1.0f, v));
            }
        } else {
            int16_t* out = static_cast<int16_t*>(audioData) + base;
            for (int c = 0; c < outCh; ++c) {
                const float v = (c < 8 ? lastOut[c] : 0.0f) * scale;
                out[c] = static_cast<int16_t>(lrintf(std::max(-1.0f, std::min(1.0f, v)) * 32767.0f));
            }
        }
    }
};

void waitForCallbackAck(Session* s, const std::atomic<bool>& ack, int maxMs) {
    if (!s->stream || s->disconnected.load(std::memory_order_acquire)) return;
    const int32_t st = gApi.getState(s->stream);
    if (st != kStateStarted && st != kStateStarting) {
        if (st == kStatePausing || st == kStateStopping) {
            waitForSettled(s->stream, 60000000LL, true);
        }
        return;
    }
    for (int i = 0; i < maxMs && !ack.load(std::memory_order_acquire); ++i) {
        if (s->disconnected.load(std::memory_order_acquire)) break;
        const int32_t curSt = gApi.getState(s->stream);
        if (curSt == kStatePaused || curSt == kStateStopped || curSt == kStateClosed || curSt == kStateDisconnected) break;
        usleep(1000);
    }
}

void onErrorCb(AAudioStream*, void* userData, int32_t error) {
    auto* s = static_cast<Session*>(userData);
    gLastErr.store(error, std::memory_order_relaxed);
    LOGW("onErrorCb err=%d", error);
    if (s) s->disconnected.store(true, std::memory_order_release);
}

int32_t onDataCb(AAudioStream*, void* userData, void* audioData, int32_t numFrames) {
    auto* s = static_cast<Session*>(userData);
    if (!s || !audioData || numFrames <= 0) return kCbContinue;
    const size_t bytesPerFrame = static_cast<size_t>(s->outCh) *
        static_cast<size_t>(s->outFmt == kFmtPcmFloat ? sizeof(float) : sizeof(int16_t));

    const uint32_t gen = s->dspResetGen.load(std::memory_order_acquire);
    if (gen != s->seenResetGen) {
        s->seenResetGen = gen;
        s->resetDspLocal();
    }

    const bool wantFlush = s->flushReq.load(std::memory_order_acquire);
    const bool wantMute = s->muteReq.load(std::memory_order_acquire);
    if (wantFlush || wantMute) {
        if (!s->mutingActive) {
            if (s->envGain > 0.0001f) {
                s->mutingActive = true;
                s->muteRemain = s->muteFrames;
            } else {
                s->envGain = 0.0f;
                std::memset(s->lastOut, 0, sizeof(s->lastOut));
                std::memset(audioData, 0, static_cast<size_t>(numFrames) * bytesPerFrame);
                if (wantFlush) s->flushAck.store(true, std::memory_order_release);
                if (wantMute) s->muteAck.store(true, std::memory_order_release);
                return kCbContinue;
            }
        }
        int32_t f = 0;
        for (; f < numFrames && s->muteRemain > 0; ++f) {
            --s->muteRemain;
            const float g = static_cast<float>(s->muteRemain) / static_cast<float>(std::max(1, s->muteFrames));
            s->writeRawScaled(audioData, f, g);
        }
        if (f < numFrames) {
            std::memset(static_cast<uint8_t*>(audioData) + static_cast<size_t>(f) * bytesPerFrame,
                0, static_cast<size_t>(numFrames - f) * bytesPerFrame);
        }
        if (s->muteRemain <= 0) {
            s->envGain = 0.0f;
            std::memset(s->lastOut, 0, sizeof(s->lastOut));
            if (wantFlush) s->flushAck.store(true, std::memory_order_release);
            if (wantMute) s->muteAck.store(true, std::memory_order_release);
        }
        return kCbContinue;
    }

    s->mutingActive = false;
    s->muteRemain = 0;

    const float vol = s->volume.load(std::memory_order_relaxed);
    uint64_t r = s->readPos.load(std::memory_order_relaxed);
    const uint64_t w = s->writePos.load(std::memory_order_acquire);
    int64_t consumed = 0;

    if (s->inRate == s->outRate) {
        const uint64_t avail = (w > r) ? (w - r) : 0;
        const int32_t n = static_cast<int32_t>(std::min<uint64_t>(avail, static_cast<uint64_t>(numFrames)));
        for (int32_t f = 0; f < n; ++f) {
            if (s->envGain < 1.0f) s->envGain = std::min(1.0f, s->envGain + s->envStepIn);
            const uint32_t idx = static_cast<uint32_t>(r) & s->ringMask;
            s->writeOutFrame(audioData, f, &s->ring[idx * static_cast<uint32_t>(s->inCh)], vol, s->envGain);
            ++r;
        }
        consumed = n;
        if (n < numFrames) {
            const int32_t tail = numFrames - n;
            const int32_t rampN = (s->envGain > 0.0001f) ? std::min<int32_t>(tail, 64) : 0;
            for (int32_t k = 0; k < rampN; ++k) {
                const float g = 1.0f - static_cast<float>(k + 1) / static_cast<float>(rampN);
                s->writeRawScaled(audioData, n + k, g);
            }
            if (n + rampN < numFrames) {
                std::memset(static_cast<uint8_t*>(audioData) + static_cast<size_t>(n + rampN) * bytesPerFrame,
                    0, static_cast<size_t>(numFrames - (n + rampN)) * bytesPerFrame);
            }
            std::memset(s->lastOut, 0, sizeof(s->lastOut));
            s->envGain = 0.0f;
        }
        s->readPos.store(r, std::memory_order_release);
        if (consumed > 0) s->framesConsumed.fetch_add(consumed, std::memory_order_release);
        return kCbContinue;
    }

    if (!s->primed) {
        if (w <= r || (w - r) < 4) {
            std::memset(audioData, 0, static_cast<size_t>(numFrames) * bytesPerFrame);
            std::memset(s->lastOut, 0, sizeof(s->lastOut));
            s->envGain = 0.0f;
            return kCbContinue;
        }
        for (int k = 0; k < 4; ++k) {
            s->popOneFiltered(r, w, s->scratch);
            for (int c = 0; c < s->inCh; ++c) s->hist[c * 4 + k] = s->scratch[c];
        }
        consumed += 4;
        s->frac = 0.0;
        s->primed = true;
    }

    int32_t f = 0;
    bool underrun = false;
    for (; f < numFrames; ++f) {
        if (s->envGain < 1.0f) s->envGain = std::min(1.0f, s->envGain + s->envStepIn);
        const float t = static_cast<float>(s->frac);
        for (int c = 0; c < s->inCh; ++c) {
            const float* h = &s->hist[c * 4];
            s->scratch[c] = hermite4(h[0], h[1], h[2], h[3], t);
        }
        s->writeOutFrame(audioData, f, s->scratch, vol, s->envGain);

        s->frac += s->step;
        const int adv = static_cast<int>(s->frac);
        if (adv > 0) {
            if (w <= r || (w - r) < static_cast<uint64_t>(adv)) {
                ++f;
                underrun = true;
                break;
            }
            s->frac -= static_cast<double>(adv);
            for (int k = 0; k < adv; ++k) {
                s->popOneFiltered(r, w, s->scratch);
                for (int c = 0; c < s->inCh; ++c) {
                    float* h = &s->hist[c * 4];
                    h[0] = h[1]; h[1] = h[2]; h[2] = h[3];
                    h[3] = s->scratch[c];
                }
            }
            consumed += adv;
        }
    }
    if (f < numFrames) {
        const int32_t tail = numFrames - f;
        const int32_t rampN = (s->envGain > 0.0001f) ? std::min<int32_t>(tail, 64) : 0;
        for (int32_t k = 0; k < rampN; ++k) {
            const float g = 1.0f - static_cast<float>(k + 1) / static_cast<float>(rampN);
            s->writeRawScaled(audioData, f + k, g);
        }
        if (f + rampN < numFrames) {
            std::memset(static_cast<uint8_t*>(audioData) + static_cast<size_t>(f + rampN) * bytesPerFrame,
                0, static_cast<size_t>(numFrames - (f + rampN)) * bytesPerFrame);
        }
        std::memset(s->lastOut, 0, sizeof(s->lastOut));
        s->envGain = 0.0f;
        if (underrun) {
            s->primed = false;
            s->frac = 0.0;
        }
    }
    s->readPos.store(r, std::memory_order_release);
    if (consumed > 0) s->framesConsumed.fetch_add(consumed, std::memory_order_release);
    return kCbContinue;
}

AAudioStream* tryOpenStream(Session* s, int32_t reqRate, int32_t reqFmt, int32_t reqSharing, int32_t reqCh) {
    AAudioStreamBuilder* b = nullptr;
    if (gApi.createStreamBuilder(&b) != kAAudioOk || !b) return nullptr;
    gApi.setDirection(b, kDirOutput);
    gApi.setSharingMode(b, reqSharing);
    gApi.setPerfMode(b, kPerfLowLatency);
    gApi.setChannelCount(b, reqCh);
    if (reqRate > 0) gApi.setSampleRate(b, reqRate);
    gApi.setFormat(b, reqFmt);
    if (gApi.setUsage) gApi.setUsage(b, kUsageMedia);
    if (gApi.setContentType) gApi.setContentType(b, kContentMusic);
    gApi.setDataCallback(b, onDataCb, s);
    gApi.setErrorCallback(b, onErrorCb, s);

    AAudioStream* stream = nullptr;
    const int32_t rc = gApi.openStream(b, &stream);
    gApi.deleteBuilder(b);
    if (rc != kAAudioOk || !stream) {
        gLastErr.store(rc, std::memory_order_relaxed);
        return nullptr;
    }
    const int32_t gotFmt = gApi.getFormat(stream);
    if (gotFmt != kFmtPcmI16 && gotFmt != kFmtPcmFloat) {
        gApi.closeStream(stream);
        return nullptr;
    }
    return stream;
}

} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_id_thuhri_tido_AAudioNative_nativeProbe(JNIEnv*, jclass) {
    return ensureApi() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_id_thuhri_tido_AAudioNative_nativeOpen(JNIEnv*, jclass, jint inSampleRate, jint inChannels, jint mode) {
    if (!ensureApi() || inSampleRate <= 0 || inChannels <= 0 || inChannels > 8) return 0;
    if (mode != kModeShared && mode != kModeExclusive) return 0;
    auto* s = new (std::nothrow) Session();
    if (!s) return 0;
    s->inRate = inSampleRate;
    s->inCh = inChannels;
    const uint32_t cap = std::max<uint32_t>(8192u, std::min<uint32_t>(65536u, nextPow2(static_cast<uint32_t>(inSampleRate / 3))));
    s->ringFrames = cap;
    s->ringMask = cap - 1u;
    s->ring.assign(static_cast<size_t>(cap) * static_cast<size_t>(inChannels), 0.0f);

    const int32_t reqCh = (inChannels == 1) ? 2 : std::min<int32_t>(inChannels, 2);
    struct Attempt { int32_t rate; int32_t fmt; int32_t sharing; bool needLowLat; };
    AAudioStream* stream = nullptr;

    if (mode == kModeShared) {
        const Attempt attempts[] = {
            { inSampleRate, kFmtPcmFloat, kSharingShared, true },
            { 48000, kFmtPcmFloat, kSharingShared, true },
            { 48000, kFmtPcmI16, kSharingShared, true },
            { 0, kFmtUnspecified, kSharingShared, false },
        };
        for (const auto& a : attempts) {
            AAudioStream* cand = tryOpenStream(s, a.rate, a.fmt, a.sharing, reqCh);
            if (!cand) continue;
            const int32_t gotShare = gApi.getSharingMode(cand);
            const int32_t gotPerf = gApi.getPerfMode(cand);
            if (gotShare != kSharingShared) {
                gApi.closeStream(cand);
                continue;
            }
            if (a.needLowLat && gotPerf != kPerfLowLatency) {
                gApi.closeStream(cand);
                continue;
            }
            stream = cand;
            break;
        }
    } else {
        const Attempt attempts[] = {
            { 48000, kFmtPcmI16, kSharingExclusive, true },
            { 0, kFmtPcmI16, kSharingExclusive, true },
            { 0, kFmtUnspecified, kSharingExclusive, true },
        };
        for (const auto& a : attempts) {
            AAudioStream* cand = tryOpenStream(s, a.rate, a.fmt, a.sharing, reqCh);
            if (!cand) continue;
            const int32_t gotShare = gApi.getSharingMode(cand);
            const int32_t gotPerf = gApi.getPerfMode(cand);
            if (gotShare != kSharingExclusive || gotPerf != kPerfLowLatency) {
                gApi.closeStream(cand);
                continue;
            }
            stream = cand;
            break;
        }
    }

    if (!stream) {
        delete s;
        return 0;
    }

    s->stream = stream;
    s->outRate = gApi.getSampleRate(stream);
    s->outCh = gApi.getChannelCount(stream);
    s->outFmt = gApi.getFormat(stream);
    s->sharing = gApi.getSharingMode(stream);
    s->perf = gApi.getPerfMode(stream);
    if (gApi.getFramesPerBurst && gApi.setBufferSize && gApi.getBufferCapacity) {
        const int32_t burst = std::max(1, gApi.getFramesPerBurst(stream));
        const int32_t capOut = gApi.getBufferCapacity(stream);
        const int32_t target = std::min(capOut, std::max(burst * 4, s->outRate / 20));
        if (target > 0) gApi.setBufferSize(stream, target);
    }
    s->bufSize = gApi.getBufferSize ? gApi.getBufferSize(stream) : (s->outRate / 20);
    s->setupFilter();
    LOGI("open ok mode=%d in=%dHz/%dch out=%dHz/%dch fmt=%d share=%d perf=%d buf=%d",
        mode, s->inRate, s->inCh, s->outRate, s->outCh, s->outFmt, s->sharing, s->perf, s->bufSize);
    return reinterpret_cast<jlong>(s);
}

JNIEXPORT jboolean JNICALL
Java_id_thuhri_tido_AAudioNative_nativeStart(JNIEnv*, jclass, jlong handle) {
    if (!handle || !gApi.ok) return JNI_FALSE;
    auto* s = reinterpret_cast<Session*>(handle);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    if (!s->stream || s->disconnected.load(std::memory_order_acquire)) return JNI_FALSE;
    s->muteReq.store(false, std::memory_order_release);
    s->muteAck.store(false, std::memory_order_relaxed);
    const int32_t st = gApi.getState(s->stream);
    if (st == kStateStarted || st == kStateStarting) return JNI_TRUE;
    const int32_t rc = gApi.requestStart(s->stream);
    if (rc != kAAudioOk) gLastErr.store(rc, std::memory_order_relaxed);
    return rc == kAAudioOk ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_id_thuhri_tido_AAudioNative_nativePause(JNIEnv*, jclass, jlong handle) {
    if (!handle || !gApi.ok) return;
    auto* s = reinterpret_cast<Session*>(handle);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    if (!s->stream) return;
    const int32_t st = gApi.getState(s->stream);
    if (st == kStateStarted || st == kStateStarting) {
        s->muteAck.store(false, std::memory_order_relaxed);
        s->muteReq.store(true, std::memory_order_release);
        waitForCallbackAck(s, s->muteAck, 45);
        gApi.requestPause(s->stream);
        waitForSettled(s->stream, 100000000LL, true);
        s->muteReq.store(false, std::memory_order_release);
        s->muteAck.store(false, std::memory_order_relaxed);
    }
}

JNIEXPORT void JNICALL
Java_id_thuhri_tido_AAudioNative_nativeFlush(JNIEnv*, jclass, jlong handle) {
    if (!handle || !gApi.ok) return;
    auto* s = reinterpret_cast<Session*>(handle);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    s->flushAck.store(false, std::memory_order_relaxed);
    s->flushReq.store(true, std::memory_order_release);
    waitForCallbackAck(s, s->flushAck, 60);
    s->readPos.store(0, std::memory_order_relaxed);
    s->writePos.store(0, std::memory_order_relaxed);
    s->framesConsumed.store(0, std::memory_order_relaxed);
    s->dspResetGen.fetch_add(1, std::memory_order_release);
    s->flushReq.store(false, std::memory_order_release);
    s->flushAck.store(false, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_id_thuhri_tido_AAudioNative_nativeClose(JNIEnv*, jclass, jlong handle) {
    if (!handle) return;
    auto* s = reinterpret_cast<Session*>(handle);
    {
        std::lock_guard<std::mutex> lock(s->apiMtx);
        if (s->stream && gApi.ok) {
            const int32_t st = gApi.getState(s->stream);
            if (st == kStateStarted || st == kStateStarting) {
                s->muteAck.store(false, std::memory_order_relaxed);
                s->muteReq.store(true, std::memory_order_release);
                waitForCallbackAck(s, s->muteAck, 45);
            }
            const int32_t st2 = gApi.getState(s->stream);
            if (st2 != kStateDisconnected && st2 != kStateClosed && st2 != kStateStopped && st2 != kStateOpen) {
                gApi.requestStop(s->stream);
                waitForSettled(s->stream, 150000000LL, false);
            }
            gApi.closeStream(s->stream);
            s->stream = nullptr;
        }
    }
    delete s;
}

JNIEXPORT jint JNICALL
Java_id_thuhri_tido_AAudioNative_nativeWriteFloat(JNIEnv* env, jclass, jlong handle, jfloatArray data, jint frames) {
    if (!handle || !data || frames <= 0) return 0;
    auto* s = reinterpret_cast<Session*>(handle);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    if (!s->stream || s->disconnected.load(std::memory_order_acquire)) return -1;
    const uint64_t w = s->writePos.load(std::memory_order_relaxed);
    const uint64_t r = s->readPos.load(std::memory_order_acquire);
    const uint64_t used = (w >= r) ? (w - r) : 0;
    const uint64_t freeFrames = (used < s->ringFrames) ? (s->ringFrames - used) : 0;
    const uint32_t n = static_cast<uint32_t>(std::min<uint64_t>(freeFrames, static_cast<uint64_t>(frames)));
    if (n == 0) return 0;

    jfloat* src = env->GetFloatArrayElements(data, nullptr);
    if (!src) return 0;
    const uint32_t ch = static_cast<uint32_t>(s->inCh);
    const uint32_t startIdx = static_cast<uint32_t>(w) & s->ringMask;
    const uint32_t first = std::min(n, s->ringFrames - startIdx);
    std::memcpy(&s->ring[startIdx * ch], src, static_cast<size_t>(first * ch) * sizeof(float));
    if (n > first) {
        std::memcpy(&s->ring[0], src + static_cast<size_t>(first * ch), static_cast<size_t>((n - first) * ch) * sizeof(float));
    }
    env->ReleaseFloatArrayElements(data, src, JNI_ABORT);
    s->writePos.store(w + n, std::memory_order_release);
    return static_cast<jint>(n);
}

JNIEXPORT void JNICALL
Java_id_thuhri_tido_AAudioNative_nativeSetVolume(JNIEnv*, jclass, jlong handle, jfloat vol) {
    if (!handle) return;
    auto* s = reinterpret_cast<Session*>(handle);
    s->volume.store(std::max(0.0f, std::min(1.0f, vol)), std::memory_order_relaxed);
}

JNIEXPORT jlong JNICALL
Java_id_thuhri_tido_AAudioNative_nativeGetPlayedFrames(JNIEnv*, jclass, jlong handle) {
    if (!handle) return 0;
    auto* s = reinterpret_cast<Session*>(handle);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    const int64_t cons = s->framesConsumed.load(std::memory_order_acquire);
    if (cons <= 0) return 0;
    int64_t hwLagIn = 0;
    if (s->stream && gApi.ok && gApi.getFramesRead && gApi.getFramesWritten) {
        const int64_t fw = gApi.getFramesWritten(s->stream);
        const int64_t fr = gApi.getFramesRead(s->stream);
        const int64_t lagOut = std::max<int64_t>(0, std::min<int64_t>(fw - fr, s->bufSize));
        hwLagIn = (lagOut * s->inRate) / std::max(1, s->outRate);
    }
    return std::max<int64_t>(0, cons - hwLagIn);
}

JNIEXPORT jint JNICALL
Java_id_thuhri_tido_AAudioNative_nativeGetRingFrames(JNIEnv*, jclass, jlong handle) {
    if (!handle) return 0;
    auto* s = reinterpret_cast<Session*>(handle);
    const uint64_t w = s->writePos.load(std::memory_order_acquire);
    const uint64_t r = s->readPos.load(std::memory_order_acquire);
    return w > r ? static_cast<jint>(w - r) : 0;
}

JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetOutSampleRate(JNIEnv*, jclass, jlong h) { return h ? reinterpret_cast<Session*>(h)->outRate : 0; }
JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetOutFormat(JNIEnv*, jclass, jlong h) { return h ? reinterpret_cast<Session*>(h)->outFmt : 0; }
JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetSharingMode(JNIEnv*, jclass, jlong h) { return h ? reinterpret_cast<Session*>(h)->sharing : -1; }
JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetPerfMode(JNIEnv*, jclass, jlong h) { return h ? reinterpret_cast<Session*>(h)->perf : -1; }
JNIEXPORT jboolean JNICALL Java_id_thuhri_tido_AAudioNative_nativeIsDisconnected(JNIEnv*, jclass, jlong h) {
    return (h && reinterpret_cast<Session*>(h)->disconnected.load(std::memory_order_acquire)) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetXRunCount(JNIEnv*, jclass, jlong h) {
    if (!h || !gApi.ok || !gApi.getXRunCount) return 0;
    auto* s = reinterpret_cast<Session*>(h);
    std::lock_guard<std::mutex> lock(s->apiMtx);
    return s->stream ? gApi.getXRunCount(s->stream) : 0;
}
JNIEXPORT jint JNICALL Java_id_thuhri_tido_AAudioNative_nativeGetLastError(JNIEnv*, jclass) {
    return gLastErr.load(std::memory_order_relaxed);
}

} // extern "C"
