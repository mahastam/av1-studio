cmake_minimum_required(VERSION 3.22.1)
project(svtav1_jni LANGUAGES C CXX)

# ==============================================================================
# Native SVT-AV1 v4.3.1 build configuration for Android arm64-v8a
# Tested for NDK 26.1.10909125 + CMake 3.22.1
# Tuned for Samsung Galaxy S20 FE 5G (Snapdragon 865 / Cortex-A77+A55 / Android 13)
#
# Expected SVT-AV1 source path: app/src/main/cpp/SVT-AV1
# ==============================================================================

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(BUILD_ENC ON CACHE BOOL "" FORCE)
set(BUILD_DEC OFF CACHE BOOL "" FORCE)
set(BUILD_APPS OFF CACHE BOOL "" FORCE)
set(BUILD_TESTING OFF CACHE BOOL "" FORCE)
set(COVERAGE OFF CACHE BOOL "" FORCE)
set(ENABLE_AVX512 OFF CACHE BOOL "" FORCE)
set(ENABLE_NEON ON CACHE BOOL "" FORCE)
set(ENABLE_NEON_DOTPROD ON CACHE BOOL "" FORCE)
set(ENABLE_NEON_I8MM OFF CACHE BOOL "" FORCE)
set(ENABLE_SVE OFF CACHE BOOL "" FORCE)
set(ENABLE_SVE2 OFF CACHE BOOL "" FORCE)
set(MOBILE_BUILD ON CACHE BOOL "" FORCE)
set(REPRODUCIBLE_BUILDS ON CACHE BOOL "" FORCE)

add_subdirectory(SVT-AV1 ${CMAKE_BINARY_DIR}/svt-av1-build EXCLUDE_FROM_ALL)

add_library(svtav1_jni SHARED
    svtav1_jni.cpp
)

target_include_directories(svtav1_jni PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}/SVT-AV1/Source/API
    ${CMAKE_BINARY_DIR}/svt-av1-build/Source/API
)

target_compile_options(svtav1_jni PRIVATE
    -O3
    -fvisibility=hidden
)

find_library(log-lib log)

target_link_libraries(svtav1_jni PRIVATE
    SvtAv1Enc
    ${log-lib}
)
