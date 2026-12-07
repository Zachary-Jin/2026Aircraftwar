package edu.hitsz.application;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public class GameActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private AudioManager audio;
    private BaseGame game;
    private BattleFrame.Result pending;
    private boolean resumed;
    private boolean boss;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Difficulty level = Difficulty.valueOf(getIntent().getStringExtra("difficulty"));
        audio = new AudioManager(this);
        game = new BaseGame(this, level, frame -> main.post(() -> onEvents(frame)));
        setContentView(game);
        Screens.insets(this);
    }

    private void onEvents(BattleFrame frame) {
        if (isFinishing() || isDestroyed()) return;
        boss = frame.boss();
        if (frame.result() != null) {
            pending = frame.result();
            if (resumed) settle();
        } else if (resumed) {
            audio.background(boss);
            for (BattleFrame.Sound effect : frame.sounds()) audio.play(effect);
        }
    }

    private void settle() {
        startActivity(new Intent(this, ResultActivity.class)
                .putExtra("difficulty", pending.difficulty().name()).putExtra("score", pending.score())
                .putExtra("endedAt", System.currentTimeMillis()).putExtra("runId", pending.runId()).putExtra("endedReason", pending.endedReason()));
        finish();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (pending != null) { settle(); return; }
        audio.resume();
        audio.background(boss);
        game.setActive(true);
    }

    @Override protected void onPause() {
        resumed = false;
        game.setActive(false);
        audio.pause();
        super.onPause();
    }

    @Override protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        audio.release();
        super.onDestroy();
    }
}
