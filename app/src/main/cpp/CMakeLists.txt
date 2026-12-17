cmake_minimum_required(VERSION 3.22.1)
project(thedialer_native CXX)

# -----------------------------------------------------------------------------
# 1. Existing Cactus Engine (.cact v2 format)
# -----------------------------------------------------------------------------
set(CACTUS_DIR ${CMAKE_CURRENT_SOURCE_DIR}/cactus/${ANDROID_ABI})

add_library(cactus_prebuilt STATIC IMPORTED)
set_target_properties(cactus_prebuilt PROPERTIES IMPORTED_LOCATION ${CACTUS_DIR}/libcactus.a)

add_library(cactus SHARED cactus_jni.cpp)
target_include_directories(cactus PRIVATE ${CACTUS_DIR})
target_compile_options(cactus PRIVATE -O2 -fvisibility=hidden)
# 16 KB page alignment is required for Android 15+/17 devices.
target_link_options(cactus PRIVATE -Wl,-z,max-page-size=16384)
target_link_libraries(cactus cactus_prebuilt log m)

# -----------------------------------------------------------------------------
# 2. Optional llama.cpp Native Runner (.gguf format, built when LLAMA_CPP_DIR exists)
# -----------------------------------------------------------------------------
if(NOT DEFINED LLAMA_CPP_DIR AND DEFINED ENV{LLAMA_CPP_DIR})
    set(LLAMA_CPP_DIR "$ENV{LLAMA_CPP_DIR}")
endif()

if(DEFINED LLAMA_CPP_DIR AND EXISTS "${LLAMA_CPP_DIR}/CMakeLists.txt")
    message(STATUS "The-Dialer: Enabling llama.cpp native build from ${LLAMA_CPP_DIR}")

    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_MTMD OFF CACHE BOOL "" FORCE)
    set(LLAMA_TOOLS_INSTALL OFF CACHE BOOL "" FORCE)
    set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
    set(LLAMA_LLGUIDANCE OFF CACHE BOOL "" FORCE)

    set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
    set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
    set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
    set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
    set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
    set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)
    # Portable ARMv8 baseline (never forces i8mm/SVE on older 4 GB ARM64 devices)
    if(ANDROID_ABI STREQUAL "arm64-v8a")
        set(GGML_CPU_ARM_ARCH "armv8-a" CACHE STRING "" FORCE)
    endif()

    add_subdirectory("${LLAMA_CPP_DIR}" llama_cpp_build EXCLUDE_FROM_ALL)

    add_library(thedialer_llama SHARED llama_jni.cpp)
    target_include_directories(thedialer_llama PRIVATE "${LLAMA_CPP_DIR}/include")
    target_compile_features(thedialer_llama PRIVATE cxx_std_17)
    target_compile_options(thedialer_llama PRIVATE -O2 -fvisibility=hidden)
    target_link_options(thedialer_llama PRIVATE -Wl,-z,max-page-size=16384)
    target_link_libraries(thedialer_llama PRIVATE llama android log)
else()
    message(STATUS "The-Dialer: LLAMA_CPP_DIR not set or missing; skipping libthedialer_llama.so (Cactus-only build)")
endif()

# -----------------------------------------------------------------------------
# 3. Isolated whisper.cpp Runner (libthedialer_whisper.so)
# Built via app/src/main/cpp/whisper/CMakeLists.txt in a standalone CMake step
# so whisper.cpp v1.8.3's ggml targets/symbols stay 100% isolated from llama.cpp.
# -----------------------------------------------------------------------------
