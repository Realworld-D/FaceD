package com.example.faced;

import android.content.res.AssetManager;
import android.graphics.Bitmap;

public class PFLD {
    public native boolean Init(AssetManager mgr);

    public native String Detect(Bitmap bitmap, boolean use_gpu);

    static {
        System.loadLibrary("pfld");
    }
}
