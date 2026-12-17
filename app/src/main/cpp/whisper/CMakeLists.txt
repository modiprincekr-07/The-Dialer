cmake_minimum_required(VERSION 3.22.1)
project(thedialer_whisper_isolated CXX C)

# Isolated CMake project for whisper.cpp (pinned to tag v1.8.3).
# Kept separate from llama.cpp's CMake invocation so whisper's internal ggml
# targets and symbols never collide with llama.cpp b13408 at build or runtime.

if(NOT DEFINED WHISPER_CPP_DIR AND DEFINED ENV{WHISPER_CPP_DIR})
    set(WHISPER_CPP_DIR "$ENV{WHISPER_CPP_DIR}")
endif()

if(NOT DEFINED WHISPER_CPP_DIR OR NOT EXISTS "${WHISPER_CPP_DIR}/CMakeLists.txt")
    message(FATAL_ERROR "WHISPER_CPP_DIR must point to a valid whisper.cpp checkout")
endif()

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(WHISPER_CURL OFF CACHE BOOL "" FORCE)
set(WHISPER_SDL2 OFF CACHE BOOL "" FORCE)
set(WHISPER_FFMPEG OFF CACHE BOOL "" FORCE)

set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_CPU_ARM_ARCH "armv8-a" CACHE STRING "" FORCE)
endif()

add_subdirectory("${WHISPER_CPP_DIR}" whisper_cpp_build EXCLUDE_FROM_ALL)

add_library(thedialer_whisper SHARED "${CMAKE_CURRENT_SOURCE_DIR}/../whisper_jni.cpp")
target_include_directories(thedialer_whisper PRIVATE "${WHISPER_CPP_DIR}/include")
target_compile_features(thedialer_whisper PRIVATE cxx_std_17)
target_compile_options(thedialer_whisper PRIVATE -O2 -fvisibility=hidden)
# Exclude static ggml/whisper archive symbols from ELF export + enforce 16 KB Android 15-17 page alignment
target_link_options(thedialer_whisper PRIVATE -Wl,--exclude-libs,ALL -Wl,-z,max-page-size=16384)
target_link_libraries(thedialer_whisper PRIVATE whisper android log)
