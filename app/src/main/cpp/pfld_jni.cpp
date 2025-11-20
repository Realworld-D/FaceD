#include <android/asset_manager_jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <jni.h>
#include <string>
#include <vector>
#include "net.h"
#include "benchmark.h"

static ncnn::Net pfld;

extern "C" {

JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void* reserved)
{
    ncnn::create_gpu_instance();
    return JNI_VERSION_1_4;
}

JNIEXPORT void JNI_OnUnload(JavaVM* vm, void* reserved)
{
    ncnn::destroy_gpu_instance();
}

JNIEXPORT jboolean JNICALL Java_com_example_faced_PFLD_Init(JNIEnv* env, jobject thiz, jobject assetManager)
{
    AAssetManager* mgr = AAssetManager_fromJava(env, assetManager);
    pfld.load_param(mgr, "pfld-sim.param");
    pfld.load_model(mgr, "pfld-sim.bin");
    return JNI_TRUE;
}

JNIEXPORT jstring JNICALL Java_com_example_faced_PFLD_Detect(JNIEnv* env, jobject thiz, jobject bitmap, jboolean use_gpu)
{
    if (use_gpu == JNI_TRUE && ncnn::get_gpu_count() == 0)
    {
        return env->NewStringUTF("no vulkan capable gpu");
    }

    AndroidBitmapInfo info;
    AndroidBitmap_getInfo(env, bitmap, &info);
    int width = info.width;
    int height = info.height;

    if (info.format != ANDROID_BITMAP_FORMAT_RGBA_8888)
        return NULL;

    ncnn::Mat in = ncnn::Mat::from_android_bitmap_resize(env, bitmap,ncnn::Mat::PIXEL_BGR,112,112);

    const float norm_vals[3] = { 1 / 255.f, 1 / 255.f, 1 / 255.f };
    in.substract_mean_normalize(0, norm_vals);

    ncnn::Extractor ex = pfld.create_extractor();
    ex.set_vulkan_compute(use_gpu);
    ex.input("input_1", in);
    ncnn::Mat out;
    ex.extract("415", out);
    float px,py;
    std::string result_str;
    for(int i=0;i<98;i++){
        px = out[2*i];
        py = out[2*i+1];
        result_str = result_str + std::to_string(px) +" "+ std::to_string(py)+" ";
    }
    jstring result = env->NewStringUTF(result_str.c_str());

    return result;
}
}
