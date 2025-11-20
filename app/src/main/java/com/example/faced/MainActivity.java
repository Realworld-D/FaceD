package com.example.faced;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;
import android.support.v4.app.ActivityCompat;
import android.support.v4.content.ContextCompat;

public class MainActivity extends Activity {
    private final static int CAMERA_REQUEST_CODE = 0x111;
    private static final int REQUEST_EXTERNAL_STORAGE = 1;
    private static String[] PERMISSIONS_STORAGE = {
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE" };

    public ImageButton button_all = null;
    public ImageButton button_eyebrow = null;
    public ImageButton button_eyes = null;
    public ImageButton button_mouth = null;
    public ImageButton button_nose = null;
    public ImageButton button_outline = null;
    public Button button_turnphoto = null;
    public Button button_turncaremadir = null;
    public boolean all = true, eyebrow = true, eyes = true, mouth = true, nose = true, outline = true, is_carame_font = true;

    public static void verifyStoragePermissions(Activity activity) {
        try {
            //检测是否有写的权限
            int permission = ActivityCompat.checkSelfPermission(activity,
                    "android.permission.WRITE_EXTERNAL_STORAGE");
            if (permission != PackageManager.PERMISSION_GRANTED) {
                // 没有写的权限，去申请写的权限，会弹出对话框
                ActivityCompat.requestPermissions(activity, PERMISSIONS_STORAGE,REQUEST_EXTERNAL_STORAGE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,  WindowManager.LayoutParams.FLAG_FULLSCREEN);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int permission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA);
            if (permission != PackageManager.PERMISSION_GRANTED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
                    Toast.makeText(this, "Please grant camera permission first", Toast.LENGTH_SHORT).show();
                } else {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST_CODE);
                }
            }
        }

        verifyStoragePermissions(this);

        //按钮脚本
        {
            button_all = findViewById(R.id.Image_all);
            button_all.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = !all;
                    if (all) {
                        eyebrow = true;
                        eyes = true;
                        mouth = true;
                        nose = true;
                        outline = true;
                    } else {
                        eyebrow = false;
                        eyes = false;
                        mouth = false;
                        nose = false;
                        outline = false;
                    }
                    onPause();
                    onResume();
                }
            });

            button_eyebrow = findViewById(R.id.Image_eyebrow);
            button_eyebrow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = false;
                    eyebrow = !eyebrow;
                    if (eyebrow && eyes && mouth && nose && outline) all = true;
                    onPause();
                    onResume();
                }
            });

            button_eyes = findViewById(R.id.Image_eyes);
            button_eyes.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = false;
                    eyes = !eyes;
                    if (eyebrow && eyes && mouth && nose && outline) all = true;
                    onPause();
                    onResume();
                }
            });

            button_mouth = findViewById(R.id.Image_mouth);
            button_mouth.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = false;
                    mouth = !mouth;
                    if (eyebrow && eyes && mouth && nose && outline) all = true;
                    onPause();
                    onResume();
                }
            });

            button_nose = findViewById(R.id.Image_nose);
            button_nose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = false;
                    nose = !nose;
                    if (eyebrow && eyes && mouth && nose && outline) all = true;
                    onPause();
                    onResume();
                }
            });

            button_outline = findViewById(R.id.Image_outlin);
            button_outline.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    all = false;
                    outline = !outline;
                    if (eyebrow && eyes && mouth && nose && outline) all = true;
                    onPause();
                    onResume();
                }
            });

            button_turncaremadir = findViewById(R.id.button_turncaremadir);
            button_turncaremadir.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    is_carame_font = !is_carame_font;
                    onPause();
                    onResume();
                }
            });

            button_turnphoto = findViewById(R.id.button_turnphoto);
            button_turnphoto.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent intent = new Intent();
                    intent.setClassName(getApplicationContext(),"com.example.faced.PhotoActivity");
                    startActivity(intent);
                }
            });
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String permissions[], int[] grantResults) {
        switch (requestCode) {
            case CAMERA_REQUEST_CODE: {
                // 如果请求被拒绝，那么通常grantResults数组为空
                if (grantResults.length > 0
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    //申请成功，进行相应操作

                } else {
                    //申请失败，可以继续向用户解释。
                }
                return;
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Face_AR fragment = (Face_AR) getFragmentManager().findFragmentById(R.id.overlapFragment);
        fragment.registTrackCallback(new Face_AR.TrackCallBack() {
            @Override
            public void onTrackdetected(final int value, final float pitch, final float roll, final float yaw, final float eye_dist,
                                        final int id, final int eyeBlink, final int mouthAh, final int headYaw, final int headPitch, final int browJump) {

            }
        });
        fragment.eyebrow = eyebrow;
        fragment.eyes = eyes;
        fragment.mouth = mouth;
        fragment.nose = nose;
        fragment.outline = outline;
        if(fragment.is_carame_font != is_carame_font){
            fragment.mSurfaceview.callOnClick();
        }
        fragment.is_carame_font = is_carame_font;
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onStart(){
        super.onStart();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }
}

