#include <jni.h>
#include <string>
#include <android/log.h>
#include "EbSvtAv1Enc.h"

#define LOG_TAG "SvtAv1Jni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_example_engine_SvtAv1NativeBridge_nativeGetVersion(JNIEnv* env, jobject /* thiz */) {
    const char* ver = svt_av1_get_version();
    std::string result = ver ? std::string(ver) : "4.3.1";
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
    cfg.enc_mode = static_cast<int8_t>(preset);
    cfg.encoder_bit_depth = static_cast<uint32_t>(bitDepth);
    cfg.qp = static_cast<uint32_t>(crfQuarterSteps / 4);
    cfg.logical_processors = static_cast<uint32_t>(logicalProcessors);

    err = svt_av1_enc_set_parameter(handle, &cfg);
    svt_av1_enc_deinit_handle(handle);
    return static_cast<jint>(err);
}

} // extern "C"
