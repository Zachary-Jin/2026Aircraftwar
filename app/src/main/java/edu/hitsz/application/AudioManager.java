package edu.hitsz.application;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;
import edu.hitsz.aircraftwar.R;

/** 在主线程管理一个循环音轨和一组可重叠的短音效。 */
final class AudioManager {
    private final Context context;
    private final SoundPool pool;
    private final EnumMap<BattleFrame.Sound, Integer> ids = new EnumMap<>(BattleFrame.Sound.class);
    private final Set<Integer> loaded = new HashSet<>();
    private MediaPlayer music;
    private int track;
    private boolean active;
    private boolean pendingOver;

    AudioManager(Context owner) {
        context = owner.getApplicationContext();
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attributes).build();
        pool.setOnLoadCompleteListener((p, id, status) -> {
            if (status == 0) loaded.add(id);
            if (pendingOver && ids.get(BattleFrame.Sound.OVER) == id && loaded.contains(id)) {
                pendingOver = false;
                play(BattleFrame.Sound.OVER);
            }
        });
        ids.put(BattleFrame.Sound.HIT, pool.load(context, R.raw.bullet_hit, 1));
        ids.put(BattleFrame.Sound.BOMB, pool.load(context, R.raw.bomb_explosion, 1));
        ids.put(BattleFrame.Sound.SUPPLY, pool.load(context, R.raw.get_supply, 1));
        ids.put(BattleFrame.Sound.OVER, pool.load(context, R.raw.game_over, 1));
    }

    void resume() {
        active = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("music", true);
    }

    void background(boolean boss) {
        if (!active) return;
        int next = boss ? R.raw.bgm_boss : R.raw.bgm;
        if (track != next || music == null) {
            if (music != null) music.release();
            track = next;
            music = MediaPlayer.create(context, next);
            if (music != null) music.setLooping(true);
        }
        if (music != null && !music.isPlaying()) music.start();
    }

    void play(BattleFrame.Sound sound) {
        if (!active) return;
        int id = ids.get(sound);
        if (loaded.contains(id)) pool.play(id, 0.85f, 0.85f, 1, 0, 1);
        else if (sound == BattleFrame.Sound.OVER) pendingOver = true;
    }

    void pause() {
        active = false;
        pendingOver = false;
        if (music != null && music.isPlaying()) music.pause();
        pool.autoPause();
    }

    void release() {
        active = false;
        pool.setOnLoadCompleteListener(null);
        pool.release();
        if (music != null) music.release();
    }
}
