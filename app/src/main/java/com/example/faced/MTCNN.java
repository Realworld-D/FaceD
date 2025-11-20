package com.example.faced;

import android.content.res.AssetManager;

public class MTCNN {

    public native boolean FaceDetectionModelInit(AssetManager mgr);

    public native int[] FaceDetect(byte[] imageDate, int imageWidth , int imageHeight, int imageChannel);

    public native boolean SetMinFaceSize(int minSize);

    public native boolean SetThreadsNumber(int threadsNumber);

    public native boolean SetTimeCount(int timeCount);

    static {
        System.loadLibrary("pfld");
    }
}
