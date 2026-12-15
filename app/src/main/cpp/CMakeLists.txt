cmake_minimum_required(VERSION 3.22.1)
project(thedialer_cactus CXX)

set(CACTUS_DIR ${CMAKE_CURRENT_SOURCE_DIR}/cactus/${ANDROID_ABI})

add_library(cactus_prebuilt STATIC IMPORTED)
set_target_properties(cactus_prebuilt PROPERTIES IMPORTED_LOCATION ${CACTUS_DIR}/libcactus.a)

add_library(cactus SHARED cactus_jni.cpp)
target_include_directories(cactus PRIVATE ${CACTUS_DIR})
target_compile_options(cactus PRIVATE -O2 -fvisibility=hidden)
# 16 KB page alignment is required for Android 15+/17 devices.
target_link_options(cactus PRIVATE -Wl,-z,max-page-size=16384)
target_link_libraries(cactus cactus_prebuilt log m)
