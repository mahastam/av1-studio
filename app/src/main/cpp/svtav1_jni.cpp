#include <jni.h>
#include <cstdio>
#include <cstdint>
#include <string>
#include <android/log.h>
#include "EbSvtAv1Enc.h"

#define LOG_TAG "SvtAv1Jni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

namespace {

std::string buildVersionString() {
#if defined(SVT_AV1_VERSION_MAJOR) && defined(SVT_AV1_VERSION_MINOR) && defined(SVT_AV1_VERSION_PATCHLEVEL)
    char buf[64];
    std::snprintf(
        buf,
        sizeof(buf),
        "%d.%d.%d",
        SVT_AV1_VERSION_MAJOR,
        SVT_AV1_VERSION_MINOR,
        SVT_AV1_VERSION_PATCHLEVEL
    );
    return std::string(buf);
#else
    return "4.3.1";
#endif
}

} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_example_engine_SvtAv1NativeBridge_nativeGetVersion(JNIEnv* env, jobject /* thiz */) {
    const std::string result = buildVersionString();
    LOGI("Loaded native SVT-AV1 encoder version: %s", result.c_str());
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT jint JNICALL
Java_com_example_engine_SvtAv1NativeBridge_nativeValidateConfig(
        JNIEnv* /* env */,
        jobject /* thiz */,
        jint width,
        jint height,
        jint preset,
        jint crfQuarterSteps,
        jint bitDepth,
        jint logicalProcessors) {
    EbComponentType* handle = nullptr;
    EbSvtAv1EncConfiguration cfg{};
    EbErrorType err = svt_av1_enc_init_handle(&handle, &cfg);
    if (err != EB_ErrorNone || handle == nullptr) {
        return static_cast<jint>(err);
    }

    cfg.source_width = static_cast<uint32_t>(width);
    cfg.source_height = static_cast<uint32_t>(height);

    // Use svt_av1_enc_parse_parameter so option parsing remains compatible with
    // SVT-AV1 v4.3.1 including fractional quarter-step CRF and logical processors.
    char buf[32];

    std::snprintf(buf, sizeof(buf), "%d", static_cast<int>(preset));
    svt_av1_enc_parse_parameter(&cfg, "preset", buf);

    const double crfValue = static_cast<double>(crfQuarterSteps) / 4.0;
    std::snprintf(buf, sizeof(buf), "%.2f", crfValue);
    svt_av1_enc_parse_parameter(&cfg, "crf", buf);

    std::snprintf(buf, sizeof(buf), "%d", static_cast<int>(bitDepth));
    svt_av1_enc_parse_parameter(&cfg, "input-depth", buf);

    std::snprintf(buf, sizeof(buf), "%d", static_cast<int>(logicalProcessors));
    svt_av1_enc_parse_parameter(&cfg, "lp", buf);

    err = svt_av1_enc_set_parameter(handle, &cfg);
    svt_av1_enc_deinit_handle(handle);
    return static_cast<jint>(err);
}

} // extern "C"
