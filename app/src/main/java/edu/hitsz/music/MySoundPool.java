package edu.hitsz.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.util.HashSet;
import java.util.Set;

import edu.hitsz.aircraftwar.R;

/**
 * 音效播放类，按课件第 23 页的建议封装 SoundPool，预加载四个短音：
 * bullet_hit 击中、bomb_explosion 炸弹、get_supply 拾取补给、game_over 游戏结束。
 */
public final class MySoundPool {

    private final SoundPool pool;
    private final int bulletHit;
    private final int bombExplosion;
    private final int getSupply;
    private final int gameOver;
    private final Set<Integer> loaded = new HashSet<>();
    private boolean enabled = true;
    private boolean pendingGameOver;

    public MySoundPool(Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attributes).build();
        bulletHit = pool.load(context, R.raw.bullet_hit, 1);
        bombExplosion = pool.load(context, R.raw.bomb_explosion, 1);
        getSupply = pool.load(context, R.raw.get_supply, 1);
        gameOver = pool.load(context, R.raw.game_over, 1);
        // 必须在四个 soundId 赋值之后再注册回调，闭包里要用到 gameOver。
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (status == 0) {
                loaded.add(sampleId);
            }
            // 结束音可能在加载完成前就触发，加载好后补播一次。
            if (pendingGameOver && sampleId == gameOver && loaded.contains(sampleId)) {
                pendingGameOver = false;
                playGameOver();
            }
        });
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pendingGameOver = false;
            pool.autoPause();
        }
    }

    /** 敌机子弹击中英雄机，或英雄机子弹击中敌机。 */
    public void playBulletHit() {
        play(bulletHit);
    }

    /** 英雄机撞到炸弹道具。 */
    public void playBombExplosion() {
        play(bombExplosion);
    }

    /** 英雄机拾取非炸弹道具。 */
    public void playGetSupply() {
        play(getSupply);
    }

    /** 游戏结束。 */
    public void playGameOver() {
        if (!play(gameOver) && enabled) {
            pendingGameOver = true;
        }
    }

    /** 切到后台时暂停正在播放的短音。 */
    public void autoPause() {
        pool.autoPause();
    }

    public void release() {
        pool.setOnLoadCompleteListener(null);
        pool.release();
    }

    private boolean play(int soundId) {
        if (!enabled || !loaded.contains(soundId)) {
            return false;
        }
        pool.play(soundId, 0.85f, 0.85f, 1, 0, 1.0f);
        return true;
    }
}
