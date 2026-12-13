package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.MotionEvent;
import android.graphics.Point;
import java.util.concurrent.atomic.AtomicReference;

import edu.hitsz.aircraftwar.R;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;

/** Surface 的生命期决定绘制线程的生命期，每个战斗帧对应 40 毫秒。 */
public final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int WIDTH = Battlefield.WIDTH;
    private static final int HEIGHT = Battlefield.HEIGHT;
    public interface Listener { void onEvents(BattleFrame frame); }
    /** 联机对战每帧回调一次分数；回调在绘制线程，页面自己节流。 */
    public interface ScoreListener { void onScore(int score, int hp, boolean over); }
    private final Listener listener;
    private volatile ScoreListener scoreListener;
    private volatile boolean showHud = true;
    private final Game game;
    private final int background;
    private final AtomicReference<Point> target = new AtomicReference<>();
    private volatile boolean active = true;
    private BattleFrame frame;
    private final ImageManager images;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private volatile boolean running;
    private Thread thread;
    // 音频由游戏主流程持有：BGM 与短音效都在本类里触发，页面只管跳转。
    private final MyMediaPlayer mediaPlayer;
    private final MySoundPool soundPool;
    private final Handler audioHandler = new Handler(Looper.getMainLooper());
    private boolean bossMusic;
    private boolean released;
    private BattleFrame.Result delivered;

    public BaseGame(Context context, Difficulty difficulty, Listener listener) {
        super(context);
        this.listener = listener;
        game = Game.create(difficulty, System.nanoTime());
        background = switch (difficulty) {
            case EASY -> R.drawable.bg;
            case NORMAL -> R.drawable.bg2;
            case HARD -> R.drawable.bg3;
        };
        images = new ImageManager(getResources());
        images.preload();
        mediaPlayer = new MyMediaPlayer(context);
        soundPool = new MySoundPool(context);
        boolean musicOn = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("music", true);
        mediaPlayer.setEnabled(musicOn);
        soundPool.setEnabled(musicOn);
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

    /** 由页面在销毁时调用，释放音频资源；本局结束或退出战斗后不再播放。 */
    public void release() {
        released = true;
        audioHandler.removeCallbacksAndMessages(null);
        mediaPlayer.release();
        soundPool.release();
    }

    @Override
    public void run() {
        while (running) {
            long start = SystemClock.uptimeMillis();
            if (!active) {
                SystemClock.sleep(Battlefield.STEP_MS);
                continue;
            }
            if (frame == null || frame.result() == null) {
                Point point = target.getAndSet(null);
                if (point != null) game.moveHero(point.x, point.y);
                boolean wasBoss = frame != null && frame.boss();
                frame = game.step();
                BattleFrame snapshot = frame;
                ScoreListener sink = scoreListener;
                if (sink != null) {
                    sink.onScore(snapshot.score(), snapshot.hp(), snapshot.result() != null);
                }
                if (snapshot.result() == null && (snapshot.boss() != wasBoss || !snapshot.sounds().isEmpty())) {
                    // 音频事件与页面暂停、恢复在同一主线程执行，绘制线程只交付快照。
                    audioHandler.post(() -> playAudio(snapshot));
                }
                if (frame.result() != null && !frame.result().equals(delivered)) {
                    delivered = frame.result();
                    listener.onEvents(frame);   // 只把结算交给页面
                }
            }
            Canvas canvas = getHolder().lockCanvas();
            if (canvas != null) {
                try {
                    drawFrame(canvas);
                } finally {
                    getHolder().unlockCanvasAndPost(canvas);
                }
            }
            SystemClock.sleep(Math.max(1, Battlefield.STEP_MS - (SystemClock.uptimeMillis() - start)));
        }
    }

    /** 联机对战页注册分数回调；不注册时不影响单机流程。 */
    public void setScoreListener(ScoreListener listener) {
        this.scoreListener = listener;
    }

    /** 联机对战页隐藏画布自带的"得分/生命/游戏结束"，改由页面叠加显示比分与血量。 */
    public void setShowHud(boolean showHud) {
        this.showHud = showHud;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            playMusic();
        } else {
            mediaPlayer.pause();
            soundPool.autoPause();
        }
    }

    private void playMusic() {
        if (bossMusic) mediaPlayer.playBossBgm();
        else mediaPlayer.playBgm();
    }

    private void playAudio(BattleFrame snapshot) {
        if (released) return;
        if (bossMusic != snapshot.boss()) {
            bossMusic = snapshot.boss();
            if (active) playMusic();
        }
        if (!active) return;
        for (BattleFrame.Sound sound : snapshot.sounds()) {
            switch (sound) {
                case HIT -> soundPool.playBulletHit();
                case SUPPLY -> soundPool.playGetSupply();
                case BOMB -> soundPool.playBombExplosion();
                case OVER -> { /* 结束音交给结算页，只播放一次。 */ }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                || event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float zoom = scale(getWidth(), getHeight());
            if (zoom > 0) {
                int x = Math.round((event.getX() - (getWidth() - WIDTH * zoom) / 2) / zoom);
                int y = Math.round((event.getY() - (getHeight() - HEIGHT * zoom) / 2) / zoom);
                target.set(new Point(x, y));
            }
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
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
        Bitmap map = images.get(background);
        canvas.drawBitmap(map, 0, frame.scroll() - HEIGHT, paint);
        canvas.drawBitmap(map, 0, frame.scroll(), paint);
        for (BattleFrame.Item item : frame.items()) {
            Bitmap bitmap = images.sprite(item.sprite());
            canvas.drawBitmap(bitmap, item.x() - bitmap.getWidth() / 2f,
                    item.y() - bitmap.getHeight() / 2f, paint);
        }
        if (showHud) {
            paint.setColor(Color.WHITE);
            paint.setTextSize(22);
            paint.setShadowLayer(3, 1, 1, Color.BLACK);
            canvas.drawText("得分 " + frame.score() + "     生命 " + frame.hp(), 14, 32, paint);
            if (frame.result() != null) {
                canvas.drawText("游戏结束", WIDTH / 2f - 44, HEIGHT / 2f, paint);
            }
            paint.clearShadowLayer();
        }
        canvas.restore();
    }
}
