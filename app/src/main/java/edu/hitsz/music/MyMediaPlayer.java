package edu.hitsz.music;

import android.content.Context;
import android.media.MediaPlayer;

import edu.hitsz.aircraftwar.R;

/**
 * 背景音乐播放类，按课件第 22 页的建议封装 MediaPlayer：
 * bgm.wav 为游戏背景音乐，bgm_boss.wav 为 Boss 背景音乐。
 * Boss 音乐出现时释放普通 BGM，保证同一时刻只有一条音轨。
 */
public final class MyMediaPlayer {

    private final Context context;
    private MediaPlayer player;
    private int current;
    private boolean enabled;

    public MyMediaPlayer(Context context) {
        // 用 Application Context，避免长生命周期的播放器持有 Activity。
        this.context = context.getApplicationContext();
    }

    /** 首页的"音乐与音效"开关。关闭时立即暂停，开启后由调用方重新播放。 */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pause();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** 播放普通背景音乐。 */
    public void playBgm() {
        play(R.raw.bgm);
    }

    /** 播放 Boss 背景音乐。 */
    public void playBossBgm() {
        play(R.raw.bgm_boss);
    }

    /** 从后台返回时继续当前音轨。 */
    public void resume() {
        if (enabled && player != null && !player.isPlaying()) {
            player.start();
        }
    }

    /** 切到后台或暂停本局时停止播放。 */
    public void pause() {
        if (player != null && player.isPlaying()) {
            player.pause();
        }
    }

    /** 彻底释放资源。 */
    public void release() {
        if (player != null) {
            player.release();
            player = null;
        }
        current = 0;
    }

    private void play(int resource) {
        if (!enabled) {
            return;
        }
        if (player == null || current != resource) {
            release();
            player = MediaPlayer.create(context, resource);
            current = resource;
            if (player != null) {
                player.setLooping(true);
            }
        }
        if (player != null && !player.isPlaying()) {
            player.start();
        }
    }
}
