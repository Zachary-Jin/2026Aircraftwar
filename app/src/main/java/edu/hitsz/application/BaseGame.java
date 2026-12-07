package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraftwar.R;

/** Surface 的生命期决定绘制线程的生命期，每个战斗帧对应 40 毫秒。 */
public final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    static final int WIDTH = 512;
    static final int HEIGHT = 768;
    private final ImageManager images;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private volatile boolean running;
    private Thread thread;

    public BaseGame(Context context) {
        super(context);
        images = new ImageManager(getResources());
        images.preload();
        getHolder().addCallback(this);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        thread = new Thread(this, "aircraft-game");
        thread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        // Canvas 的实际宽高决定本帧缩放，兼容不同屏幕比例。
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (thread != null) {
            try {
                thread.join();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            thread = null;
        }
    }

    @Override
    public void run() {
        while (running) {
            long start = SystemClock.uptimeMillis();
            Canvas canvas = getHolder().lockCanvas();
            if (canvas != null) {
                try {
                    drawFrame(canvas);
                } finally {
                    getHolder().unlockCanvasAndPost(canvas);
                }
            }
            SystemClock.sleep(Math.max(1, 40 - (SystemClock.uptimeMillis() - start)));
        }
    }

    private static float scale(int width, int height) {
        return Math.min(width / (float) WIDTH, height / (float) HEIGHT);
    }

    private void drawFrame(Canvas canvas) {
        float zoom = scale(canvas.getWidth(), canvas.getHeight());
        canvas.drawColor(Color.rgb(13, 24, 37));
        canvas.save();
        canvas.translate((canvas.getWidth() - WIDTH * zoom) / 2,
                (canvas.getHeight() - HEIGHT * zoom) / 2);
        canvas.scale(zoom, zoom);
        canvas.clipRect(0, 0, WIDTH, HEIGHT);
        canvas.drawBitmap(images.get(R.drawable.bg), 0, 0, paint);
        Bitmap hero = images.get(R.drawable.hero);
        canvas.drawBitmap(hero, (WIDTH - hero.getWidth()) / 2f,
                HEIGHT - 1.5f * hero.getHeight(), paint);
        canvas.restore();
    }
}
