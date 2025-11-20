#include <android/asset_manager_jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <jni.h>
#include <string>
#include <vector>
#include "net.h"
#include "mtcnn.h"
using namespace std;
static MTCNN *mtcnn;

//sdk是否初始化成功
bool detection_sdk_init_ok = false;

extern "C" {

JNIEXPORT jboolean JNICALL Java_com_example_faced_MTCNN_FaceDetectionModelInit(JNIEnv *env, jobject instance,jobject assetManager) {
    AAssetManager* mgr = AAssetManager_fromJava(env, assetManager);
    mtcnn = new MTCNN();
    mtcnn->Pnet.load_param(mgr, "det1.param");
    mtcnn->Pnet.load_model(mgr,"det1.bin");
    mtcnn->Rnet.load_param(mgr, "det2.param");
    mtcnn->Rnet.load_model(mgr,"det2.bin");
    mtcnn->Onet.load_param(mgr, "det3.param");
    mtcnn->Onet.load_model(mgr,"det3.bin");
    mtcnn->SetMinFace(40);
    detection_sdk_init_ok = true;
    return detection_sdk_init_ok;
}

JNIEXPORT jintArray JNICALL Java_com_example_faced_MTCNN_FaceDetect(JNIEnv *env, jobject instance, jbyteArray imageDate_,
                                    jint imageWidth, jint imageHeight, jint imageChannel) {

    int tImageDateLen = env->GetArrayLength(imageDate_);
    jbyte *imageDate = env->GetByteArrayElements(imageDate_, NULL);
    unsigned char *faceImageCharDate = (unsigned char*)imageDate;
    ncnn::Mat ncnn_img;
    if(imageChannel==3) {
        ncnn_img = ncnn::Mat::from_pixels(faceImageCharDate, ncnn::Mat::PIXEL_BGR2RGB,imageWidth, imageHeight);
    }else{
        ncnn_img = ncnn::Mat::from_pixels(faceImageCharDate, ncnn::Mat::PIXEL_RGBA2RGB, imageWidth, imageHeight);
    }
    std::vector<Bbox> finalBbox;
    mtcnn->detect(ncnn_img, finalBbox);
    int32_t num_face = static_cast<int32_t>(finalBbox.size());

    int out_size = 1+num_face*14;
    int *faceInfo = new int[out_size];
    faceInfo[0] = num_face;
    for(int i=0;i<num_face;i++){
        faceInfo[14*i+1] = finalBbox[i].x1;//left
        faceInfo[14*i+2] = finalBbox[i].y1;//top
        faceInfo[14*i+3] = finalBbox[i].x2;//right
        faceInfo[14*i+4] = finalBbox[i].y2;//bottom
        for (int j =0;j<10;j++){
            faceInfo[14*i+5+j]=static_cast<int>(finalBbox[i].ppoint[j]);
        }
    }

    jintArray tFaceInfo = env->NewIntArray(out_size);
    env->SetIntArrayRegion(tFaceInfo,0,out_size,faceInfo);
    delete[] faceInfo;
    env->ReleaseByteArrayElements(imageDate_, imageDate, 0);
    return tFaceInfo;
}

JNIEXPORT jboolean JNICALL Java_com_example_faced_MTCNN_SetMinFaceSize(JNIEnv *env, jobject instance, jint minSize) {
    if(minSize<=20){
        minSize=20;
    }
    mtcnn->SetMinFace(minSize);
    return true;
}

JNIEXPORT jboolean JNICALL Java_com_example_faced_MTCNN_SetThreadsNumber(JNIEnv *env, jobject instance, jint threadsNumber) {
    mtcnn->SetNumThreads(threadsNumber);
    return  true;
}

JNIEXPORT jboolean JNICALL Java_com_example_faced_MTCNN_SetTimeCount(JNIEnv *env, jobject instance, jint timeCount) {
    mtcnn->SetTimeCount(timeCount);
    return true;

}

}