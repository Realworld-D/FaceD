package com.example.faced;

import java.nio.ByteBuffer;
import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.hardware.Camera;
import android.hardware.Camera.PreviewCallback;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.renderscript.Allocation;
import android.renderscript.Element;
import android.renderscript.RenderScript;
import android.renderscript.ScriptIntrinsicYuvToRGB;
import android.renderscript.Type;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

public class Face_AR extends Camera_Set {

    private static final int MESSAGE_DRAW_POINTS = 100;

    public Bitmap Image = null;
    private int width = 480;
    private int height = 640;

    private MTCNN mtcnn = new MTCNN();
    public int minFaceSize = 40;
    public int testTimeCount = 1;
    public int threadsNumber = 4;

    private PFLD pfld = new PFLD();
    public float[] px = new float[98] ;
    public float[] py = new float[98] ;

    private TrackCallBack mListener;
    private HandlerThread mHandlerThread;
    private Handler mHandler;
    private byte mNv21Data[];
    private byte[] mTmpBuffer;
    private Object lockObj = new Object();
    private boolean mIsPaused = false;

    public boolean eyebrow = true, eyes = true, mouth = true, nose = true, outline = true, is_carame_font = true;

    Paint paint_rect = new Paint();
    Paint paint_point = new Paint();
    Paint paint_line = new Paint();
    Paint paint_text = new Paint();

    private static RenderScript mRS = null;
    private static ScriptIntrinsicYuvToRGB mYuvToRgb = null;
    private static Allocation ain = null;
    private static Allocation aOut = null;
    private static Bitmap bitmap = null;

    @SuppressLint("NewApi")
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);

        mNv21Data = new byte[PREVIEW_WIDTH * PREVIEW_HEIGHT * 2];
        mTmpBuffer = new byte[PREVIEW_WIDTH * PREVIEW_HEIGHT * 2];
        mHandlerThread = new HandlerThread("DrawFacePointsThread");
        mHandlerThread.start();
        mHandler = new Handler(mHandlerThread.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                if (msg.what == MESSAGE_DRAW_POINTS) {
                    synchronized (lockObj)
                    {
                        if(!mIsPaused) {
                            handleDrawPoints();
                        }
                    }

                }
            }
        };
        this.setPreviewCallback(new PreviewCallback() {
            @Override
            public void onPreviewFrame(byte[] data, Camera camera) {
                synchronized (mNv21Data) {
                    System.arraycopy(data, 0, mNv21Data, 0, data.length);
                }
                mHandler.removeMessages(MESSAGE_DRAW_POINTS);
                mHandler.sendEmptyMessage(MESSAGE_DRAW_POINTS);
            }
        });

        //模型加载
        boolean mtcnn_init = mtcnn.FaceDetectionModelInit(getResources().getAssets());
        if (mtcnn_init)
        {
            Log.e("CameraActivity", "Camera mtcnn Init success");
        }

        mtcnn.SetMinFaceSize(minFaceSize);
        mtcnn.SetTimeCount(testTimeCount);
        mtcnn.SetThreadsNumber(threadsNumber);

        boolean ret_init = pfld.Init(getResources().getAssets());
        if (!ret_init)
        {
            Log.e("CameraActivity", "Camera pfld Init success");
        }

        //画图工具加载：框
        paint_rect.setColor(Color.WHITE);
        paint_rect.setStyle(Paint.Style.STROKE);
        paint_rect.setStrokeWidth(1);

        if (mRS == null) {
            mRS = RenderScript.create(getContext());
            mYuvToRgb = ScriptIntrinsicYuvToRGB.create(mRS, Element.U8_4(mRS));
            Type.Builder tb = new Type.Builder(mRS, Element.createPixel(mRS, Element.DataType.UNSIGNED_8, Element.DataKind.PIXEL_YUV));
            tb.setX(height);
            tb.setY(width);
            tb.setMipmaps(false);
            tb.setYuvFormat(17);
            ain = Allocation.createTyped(mRS, tb.create(), 1);
            Type.Builder tb2 = new Type.Builder(mRS, Element.RGBA_8888(mRS));
            tb2.setX(height);
            tb2.setY(width);
            tb2.setMipmaps(false);
            aOut = Allocation.createTyped(mRS, tb2.create(), 0);
            bitmap = Bitmap.createBitmap(height,width, Bitmap.Config.ARGB_8888);
        }

        return view;
    }

    private void handleDrawPoints() {

        synchronized (mNv21Data) {
            System.arraycopy(mNv21Data, 0, mTmpBuffer, 0, mNv21Data.length);
        }

        boolean frontCamera = (CameraFacing == Camera.CameraInfo.CAMERA_FACING_FRONT);
        ain.copyFrom(mTmpBuffer);
        mYuvToRgb.setInput(ain);
        mYuvToRgb.forEach(aOut);
        aOut.copyTo(bitmap);
        Matrix m = new Matrix();
        m.postRotate((float)mCameraInfo.orientation);
        Image = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), m, false);

        {
            //检测流程
            byte[] imageDate = getPixelsRGBA(Image);

            int faceInfo[] = null;
            faceInfo = mtcnn.FaceDetect(imageDate, width, height, 4);

            if (!mOverlap.getHolder().getSurface().isValid()) {
                return;
            }
            Canvas canvas = mOverlap.getHolder().lockCanvas();
            if (canvas == null)
                return;

            canvas.drawColor(0, PorterDuff.Mode.CLEAR);
            canvas.setMatrix(getMatrix());

            if (faceInfo.length > 1) {
                int faceNum = faceInfo[0];
                for (int i = 0; i < faceNum; i++) {
                    int left, top, right, bottom;
                    left = faceInfo[1 + 14 * i];
                    top = faceInfo[2 + 14 * i];
                    right = faceInfo[3 + 14 * i];
                    bottom = faceInfo[4 + 14 * i];

                    if(frontCamera){
                        canvas.drawRect(PREVIEW_HEIGHT - left, top, PREVIEW_HEIGHT -right, bottom, paint_rect);
                    }
                    else {
                        canvas.drawRect(left, top, right, bottom, paint_rect);
                    }

                    {
                        Bitmap cutBitmap = Bitmap.createBitmap(Image, left, top, right - left, bottom - top);

                        float strokeWidth = Math.max(1.0f,(right - left)/150.0f);
                        paint_line.setStrokeWidth(Math.max(1.0f,(right - left)/200.0f));
                        paint_text.setTextSize(Math.max(10.0f,(right - left)/16.0f));
                        //pfld
                        String result = pfld.Detect(cutBitmap, true);
                        String[] arr = result.split("\\s+");
                        for (int j = 0; j < arr.length / 2; j++) {
                            px[j] = Float.parseFloat(arr[j * 2]) * cutBitmap.getWidth();
                            py[j] = Float.parseFloat(arr[j * 2 + 1]) * cutBitmap.getHeight();

                            if(frontCamera){
                                px[j] = PREVIEW_HEIGHT - (left + px[j]);
                                py[j] = top + py[j];
                            }
                            else {
                                px[j] = left + px[j];
                                py[j] = top + py[j];
                            }
                        }
                        if(frontCamera){
                            canvas.drawRect(PREVIEW_HEIGHT - left, top, PREVIEW_HEIGHT -right, bottom, paint_rect);
                        }
                        else {
                            canvas.drawRect(left, top, right, bottom, paint_rect);
                        }
                        if(frontCamera){
                            float w = Math.max(15.0f,(right-left)/8.0f);
                            if (eyebrow) {
                                paint_point.setColor(Color.rgb(255, 20, 20));
                                paint_line.setColor(Color.rgb(255, 20, 20));
                                paint_text.setColor(Color.rgb(255, 20, 20));
                                for (int j = 33; j < 51; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[33],py[33],px[33]+w,py[33],paint_line);
                                canvas.drawText("眉毛",px[33]+w, py[33],paint_text);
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
                                canvas.drawLine(px[72],py[72],px[72]-w,py[72],paint_line);
                                canvas.drawText("眼睛",px[72]-2*w, py[72],paint_text);
                            }
                            if (mouth) {
                                paint_point.setColor(Color.rgb(20, 255, 20));
                                paint_line.setColor(Color.rgb(20, 255, 20));
                                paint_text.setColor(Color.rgb(20, 255, 20));
                                for (int j = 76; j < 96; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[82],py[82],px[82]-w,py[82],paint_line);
                                canvas.drawText("嘴巴",px[82]-2*w, py[82],paint_text);
                            }
                            if (nose) {
                                paint_point.setColor(Color.rgb(57, 168, 243));
                                paint_line.setColor(Color.rgb(57, 168, 243));
                                paint_text.setColor(Color.rgb(57, 168, 243));
                                for (int j = 51; j < 60; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[55],py[55],px[55]+w,py[55],paint_line);
                                canvas.drawText("鼻子",px[55]+w, py[55],paint_text);
                            }
                            if (outline) {
                                paint_point.setColor(Color.rgb(255, 20, 255));
                                paint_line.setColor(Color.rgb(255, 20, 255));
                                paint_text.setColor(Color.rgb(255, 20, 255));
                                for (int j = 0; j < 33; j++) {
                                    canvas.drawCircle(px[j], py[j], strokeWidth, paint_point);
                                }
                                canvas.drawLine(px[8],py[8],px[8]+w,py[8],paint_line);
                                canvas.drawText("轮廓",px[8]+w, py[8],paint_text);
                            }
                        }
                        else {
                            float w = Math.max(15.0f,(right-left)/8.0f);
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
            } else {
                Log.e("CameraActivity", "未检测到人脸");
            }
            mOverlap.getHolder().unlockCanvasAndPost(canvas);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        this.mIsPaused = false;
    }

    @Override
    public void onPause() {
        mHandler.removeMessages(MESSAGE_DRAW_POINTS);
        mIsPaused = true;
        super.onPause();
    }

    public void registTrackCallback(TrackCallBack callback) {
        mListener = callback;
    }

    public interface TrackCallBack {
        void onTrackdetected(int value, float pitch, float roll, float yaw, float eye_dist,
                             int id, int eyeBlink, int mouthAh, int headYaw, int headPitch, int browJump);
    }

    private byte[] getPixelsRGBA(Bitmap image) {
        int bytes = image.getByteCount();
        ByteBuffer buffer = ByteBuffer.allocate(bytes);
        image.copyPixelsToBuffer(buffer);
        byte[] temp = buffer.array(); // Get the underlying array containing the
        return temp;
    }
}

