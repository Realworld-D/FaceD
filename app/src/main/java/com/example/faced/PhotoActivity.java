package com.example.faced;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;

import java.io.FileNotFoundException;
import java.nio.ByteBuffer;

public class PhotoActivity extends Activity {

    public ImageButton button_all = null;
    public ImageButton button_eyebrow = null;
    public ImageButton button_eyes = null;
    public ImageButton button_mouth = null;
    public ImageButton button_nose = null;
    public ImageButton button_outline = null;
    public Button photo_button_turncaremadir = null;
    public Button photo_button = null;
    private ImageView imageView;
    private Bitmap yourSelectedImage = null;
    private static final int SELECT_IMAGE = 1;
    public boolean all = true, eyebrow = true, eyes = true, mouth = true, nose = true, outline = true;

    private MTCNN mtcnn = new MTCNN();
    public int minFaceSize = 40;
    public int testTimeCount = 1;
    public int threadsNumber = 4;

    private PFLD pfld = new PFLD();
    public float[] px = new float[98] ;
    public float[] py = new float[98] ;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_photo);

        imageView = findViewById(R.id.imageView);

        Intent i = new Intent(Intent.ACTION_PICK);
        i.setType("image/*");
        startActivityForResult(i, SELECT_IMAGE);

        button_all = findViewById(R.id.photo_Image_all);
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
                Face_Detect();
            }
        });

        button_eyebrow = findViewById(R.id.photo_Image_eyebrow);
        button_eyebrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                all = false;
                eyebrow = !eyebrow;
                if (eyebrow && eyes && mouth && nose && outline) all = true;
                Face_Detect();
            }
        });

        button_eyes = findViewById(R.id.photo_Image_eyes);
        button_eyes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                all = false;
                eyes = !eyes;
                if (eyebrow && eyes && mouth && nose && outline) all = true;
                Face_Detect();
            }
        });

        button_mouth = findViewById(R.id.photo_Image_mouth);
        button_mouth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                all = false;
                mouth = !mouth;
                if (eyebrow && eyes && mouth && nose && outline) all = true;
                Face_Detect();
            }
        });

        button_nose = findViewById(R.id.photo_Image_nose);
        button_nose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                all = false;
                nose = !nose;
                if (eyebrow && eyes && mouth && nose && outline) all = true;
                Face_Detect();
            }
        });

        button_outline = findViewById(R.id.photo_Image_outlin);
        button_outline.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                all = false;
                outline = !outline;
                if (eyebrow && eyes && mouth && nose && outline) all = true;
                Face_Detect();

            }
        });

        photo_button = findViewById(R.id.photo_button_turnphoto);
        photo_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent i = new Intent(Intent.ACTION_PICK);
                i.setType("image/*");
                startActivityForResult(i, SELECT_IMAGE);
            }
        });

        photo_button_turncaremadir = findViewById(R.id.photo_button_turncaremadir);
        photo_button_turncaremadir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });
    }

    @Override
    protected void onStart(){
        super.onStart();
        //模型初始化
        mtcnn.FaceDetectionModelInit(getAssets());
        mtcnn.SetMinFaceSize(minFaceSize);
        mtcnn.SetTimeCount(testTimeCount);
        mtcnn.SetThreadsNumber(threadsNumber);
        pfld.Init(getAssets());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data)
    {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && null != data) {
            Uri selectedImage = data.getData();

            try
            {
                if (requestCode == SELECT_IMAGE) {
                    Bitmap bitmap = decodeUri(selectedImage);
                    yourSelectedImage = bitmap.copy(Bitmap.Config.ARGB_8888, true);
                    imageView.setImageBitmap(bitmap);
                    Face_Detect();
                }
            }
            catch (FileNotFoundException e)
            {
                Log.e("MainActivity", "FileNotFoundException");
                return;
            }
        }
    }

    private Bitmap decodeUri(Uri selectedImage) throws FileNotFoundException
    {
        // Decode image size
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeStream(getContentResolver().openInputStream(selectedImage), null, o);

        // The new size we want to scale to
        final int REQUIRED_SIZE = 400;

        // Find the correct scale value. It should be the power of 2.
        int width_tmp = o.outWidth, height_tmp = o.outHeight;
        int scale = 1;
        while (true) {
            if (width_tmp / 2 < REQUIRED_SIZE
                    || height_tmp / 2 < REQUIRED_SIZE) {
                break;
            }
            width_tmp /= 2;
            height_tmp /= 2;
            scale *= 2;
        }

        // Decode with inSampleSize
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = scale;
        return BitmapFactory.decodeStream(getContentResolver().openInputStream(selectedImage), null, o2);
    }

    private byte[] getPixelsRGBA(Bitmap image) {
        int bytes = image.getByteCount();
        ByteBuffer buffer = ByteBuffer.allocate(bytes);
        image.copyPixelsToBuffer(buffer);
        byte[] temp = buffer.array(); // Get the underlying array containing the
        return temp;
    }

    private void Face_Detect(){
        //检测流程
        if (yourSelectedImage == null) { return; }
        int width = yourSelectedImage.getWidth();
        int height = yourSelectedImage.getHeight();
        byte[] imageDate = getPixelsRGBA(yourSelectedImage);

        int faceInfo[] = null;
        faceInfo = mtcnn.FaceDetect(imageDate, width, height, 4);

        if(faceInfo.length>1){

            Paint paint_rect = new Paint();
            paint_rect.setColor(Color.WHITE);
            paint_rect.setStyle(Paint.Style.STROKE);
            paint_rect.setStrokeWidth(1);  //线的宽度

            Paint paint_point = new Paint();
            Paint paint_line = new Paint();
            Paint paint_text = new Paint();

            int faceNum = faceInfo[0];
            //infoResult.setText("检测到" + faceNum + "张人脸");
            Bitmap drawBitmap = yourSelectedImage.copy(Bitmap.Config.ARGB_8888, true);

            for(int i=0;i<faceNum;i++) {
                int left, top, right, bottom;
                left = faceInfo[1+14*i];
                top = faceInfo[2+14*i];
                right = faceInfo[3+14*i];
                bottom = faceInfo[4+14*i];
                Bitmap cutBitmap = Bitmap.createBitmap(drawBitmap,left,top,right - left,bottom - top);

                float strokeWidth = Math.max(1.0f,(right - left)/150.0f);
                paint_line.setStrokeWidth(Math.max(1.0f,(right - left)/200.0f));
                paint_text.setTextSize(Math.max(18.0f,(right - left)/16.0f));

                //pfld
                String result = pfld.Detect(cutBitmap, true);

                if (result == null)
                {
                    //infoResult.setText("标志点检测失败");
                }
                else
                {
                    //infoResult.setText(result);
                    String [] arr = result.split("\\s+");
                    if(arr.length != 196){
                        //infoResult.setText("标志点检测失败");
                    }
                    else {
                        //float x1 = 9999,y1 = 9999,x2=0;

                        for(int j=0;j<arr.length/2;j++){
                            px[j] = Float.parseFloat(arr[j*2])*cutBitmap.getWidth() + left;
                            py[j] = Float.parseFloat(arr[j*2+1])*cutBitmap.getHeight() + top;
                            //x1 = Math.min(x1,px[j]);
                            //y1 = Math.min(y1,py[j]);
                            //x2 = Math.max(x2,px[j]);
                        }

                        //二次检测
                                /*left = Math.round(x1)-4;
                                top = Math.round(y1)-4;
                                right = Math.round(x2)+4;
                                cutBitmap = Bitmap.createBitmap(drawBitmap,left,top,right - left,bottom - top);
                                String [] arr2 = pfld.Detect(cutBitmap, false).split("\\s+");
                                for(int j=0;j<arr2.length/2;j++){
                                    px[j] = Float.parseFloat(arr2[j*2])*cutBitmap.getWidth() + left;
                                    py[j] = Float.parseFloat(arr2[j*2+1])*cutBitmap.getHeight() + top;
                                }*/

                        Canvas canvas = new Canvas(drawBitmap);

                                /*Canvas canvas = new Canvas(drawBitmap);
                                Paint paint = new Paint();
                                for (int j = 0; j < 98; j++) {
                                    paint.setColor(Color.RED);
                                    paint.setStyle(Paint.Style.FILL);
                                    canvas.drawCircle(px[j], py[j],2 , paint);
                                }
                                paint.setColor(Color.WHITE);
                                paint.setStyle(Paint.Style.STROKE);
                                paint.setStrokeWidth(1);
                                canvas.drawRect(left,top,right,bottom,paint);*/

                        canvas.drawRect(left,top,right,bottom,paint_rect);

                        {
                            float w = Math.max(30.0f,(right-left)/8.0f);
                            if (eyebrow) {
                                paint_point.setColor(Color.rgb(255, 20, 20));
                                paint_line.setColor(Color.rgb(255, 20, 20));
                                paint_text.setColor(Color.rgb(255, 20, 20));
                                for (int j = 33; j < 51; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[46],py[46],px[46]+w,py[46],paint_line);
                                canvas.drawText("眉毛",px[46]+w, py[46],paint_text);
                            }
                            if (eyes) {
                                paint_point.setColor(Color.rgb(255, 255, 20));
                                paint_line.setColor(Color.rgb(255, 255, 20));
                                paint_text.setColor(Color.rgb(255, 255, 20));
                                for (int j = 60; j < 76; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawCircle(px[96], py[96], strokeWidth, paint_point);
                                canvas.drawCircle(px[97], py[97], strokeWidth, paint_point);
                                canvas.drawLine(px[60],py[60],px[60]-w,py[60],paint_line);
                                canvas.drawText("眼睛",px[60]-2*w, py[60],paint_text);
                            }
                            if (mouth) {
                                paint_point.setColor(Color.rgb(20, 255, 20));
                                paint_line.setColor(Color.rgb(20, 255, 20));
                                paint_text.setColor(Color.rgb(20, 255, 20));
                                for (int j = 76; j < 96; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[76],py[76],px[76]-w,py[76],paint_line);
                                canvas.drawText("嘴巴",px[76]-2*w, py[76],paint_text);
                            }
                            if (nose) {
                                paint_point.setColor(Color.rgb(57, 168, 243));
                                paint_line.setColor(Color.rgb(57, 168, 243));
                                paint_text.setColor(Color.rgb(57, 168, 243));
                                for (int j = 51; j < 60; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[59],py[59],px[59]+w,py[59],paint_line);
                                canvas.drawText("鼻子",px[59]+w, py[59],paint_text);
                            }
                            if (outline) {
                                paint_point.setColor(Color.rgb(255, 20, 255));
                                paint_line.setColor(Color.rgb(255, 20, 255));
                                paint_text.setColor(Color.rgb(255, 20, 255));
                                for (int j = 0; j < 33; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[24],py[24],px[24]+w,py[24],paint_line);
                                canvas.drawText("轮廓",px[24]+w, py[24],paint_text);
                            }
                        }
                    }
                }
            }
            imageView.setImageBitmap(drawBitmap);
        }
    }
}
