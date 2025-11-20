cmake_minimum_required(VERSION 3.10)

set(ncnn_DIR ${CMAKE_SOURCE_DIR}/ncnn-20210720-android-vulkan/${ANDROID_ABI}/lib/cmake/ncnn)
find_package(ncnn REQUIRED)

add_library(pfld SHARED pfld_jni.cpp mtcnn_jni.cpp mtcnn.h  mtcnn.cpp)

find_library(  log-lib log )
target_link_libraries(pfld
        ncnn
        jnigraphics
        z
        ${log-lib})