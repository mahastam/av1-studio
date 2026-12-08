cmake_minimum_required(VERSION 3.22.1)
project(svtav1_jni LANGUAGES C CXX)

# ==============================================================================
# Native SVT-AV1 v4.3.1 build configuration for Android arm64-v8a
# Tuned for Samsung Galaxy S20 FE 5G (Snapdragon 865 / Cortex-A77+A55 / Android 13)
#
# To activate:
#   git clone --depth 1 --branch v4.3.1 https://github.com/AOMediaCodec/SVT-AV1.git app/src/main/cpp/SVT-AV1
#   ./gradlew :app:assembleRelease
# ==============================================================================

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(BUILD_APPS OFF CACHE BOOL "" FORCE)
set(BUILD_TESTING OFF CACHE BOOL "" FORCE)
set(BUILD_DEC OFF CACHE BOOL "" FORCE)
set(ENABLE_NEON ON CACHE BOOL "" FORCE)
set(ENABLE_NEON_DOTPROD ON CACHE BOOL "" FORCE)
set(SVT_AV1_MOBILE_BUILD ON CACHE BOOL "" FORCE)

add_subdirectory(SVT-AV1 ${CMAKE_BINARY_DIR}/svt-av1-build)

add_library(svtav1_jni SHARED
    svtav1_jni.cpp
)

target_include_directories(svtav1_jni PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/SVT-AV1/Source/API
)

target_compile_options(svtav1_jni PRIVATE
    -O3
    -fvisibility=hidden
)

find_library(log-lib log)

target_link_libraries(svtav1_jni
    SvtAv1Enc
    ${log-lib}
)
