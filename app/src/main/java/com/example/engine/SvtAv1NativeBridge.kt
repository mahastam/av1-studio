package com.example.engine

/**
 * Safe JNI bridge for native AOMediaCodec/SVT-AV1 v4.3.1 (`libsvtav1_jni.so`).
 *
 * If the project is exported and built with the SVT-AV1 v4.3.1 C/C++ source tree placed at
 * `app/src/main/cpp/SVT-AV1`, Gradle automatically compiles `libsvtav1_jni.so` for `arm64-v8a`
 * (Snapdragon 865 NEON/dotprod) and this bridge becomes active automatically.
 *
 * When not compiled in, [isAvailable] returns false cleanly so the app uses AndroidX Media3
 * Transformer honestly without mocking or crashing.
 */
object SvtAv1NativeBridge {

    const val TARGET_SVT_VERSION = "4.3.1"
    const val REPO_URL = "https://github.com/AOMediaCodec/SVT-AV1.git"

    val isAvailable: Boolean
    val loadedVersion: String?
    val loadError: String?

    init {
        var loaded = false
        var version: String? = null
        var err: String? = null
        try {
            System.loadLibrary("svtav1_jni")
            version = nativeGetVersion()
            loaded = true
        } catch (t: UnsatisfiedLinkError) {
            err = t.message
        } catch (t: SecurityException) {
            err = t.message
        }
        isAvailable = loaded
        loadedVersion = version
        loadError = err
    }

    val ndkCloneCommand: String =
        "git clone --depth 1 --branch v$TARGET_SVT_VERSION $REPO_URL app/src/main/cpp/SVT-AV1\n" +
            "./gradlew :app:assembleRelease"

    private external fun nativeGetVersion(): String

    external fun nativeValidateConfig(
        width: Int,
        height: Int,
        preset: Int,
        crfQuarterSteps: Int,
        bitDepth: Int,
        logicalProcessors: Int
    ): Int
}
