package edu.hitsz.application;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;

import edu.hitsz.music.MySoundPool;
import edu.hitsz.score.*;
import edu.hitsz.aircraftwar.R;

public class ResultActivity extends Activity {
    private MySoundPool soundPool;
    private boolean announced;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_result);
        Screens.insets(this);
        Difficulty level = Difficulty.valueOf(getIntent().getStringExtra("difficulty"));
        int score = getIntent().getIntExtra("score", 0);
        ((TextView) findViewById(R.id.result)).setText(getString(R.string.round_score, level.title, score));
        findViewById(R.id.replay).setOnClickListener(v -> {
            startActivity(new Intent(this, GameActivity.class).putExtra("difficulty", level.name()));
            finish();
        });
        findViewById(R.id.menu).setOnClickListener(v -> finish());
        findViewById(R.id.save).setOnClickListener(v -> save(level, score));
        soundPool = new MySoundPool(this);
        announced = state != null && state.getBoolean("announced");
    }

    private void save(Difficulty level, int score) {
        EditText input = findViewById(R.id.nickname);
        String name = input.getText().toString().trim();
        if (name.isEmpty()) { input.setError("请输入昵称"); return; }
        findViewById(R.id.save).setEnabled(false);
        ScoreEntry entry = new ScoreEntry();
        entry.runId = getIntent().getStringExtra("runId");
        entry.endedAt = getIntent().getLongExtra("endedAt", System.currentTimeMillis());
        entry.difficulty = level.name();
        entry.endedReason = getIntent().getStringExtra("endedReason");
        entry.score = score;
        entry.nickname = name;
        entry.syncState = ScoreEntry.PENDING;
        // 先写本机，再安排联网任务；重复进入结算页也只保留同一局成绩。
        ScoreDatabase.IO.execute(() -> {
            try {
                ScoreDatabase.get(this).scores().insert(entry);
                UploadWorker.schedule(getApplicationContext(), entry.runId, false);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    startActivity(new Intent(this, RankActivity.class).putExtra("difficulty", level.name()));
                    finish();
                });
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    findViewById(R.id.save).setEnabled(true);
                    Toast.makeText(this, "保存未完成，请重试", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        soundPool.setEnabled(getSharedPreferences("settings", MODE_PRIVATE).getBoolean("music", true));
        if (!announced) {
            announced = true;
            soundPool.playGameOver();
        }
    }

    @Override protected void onPause() {
        soundPool.setEnabled(false);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("announced", announced);
    }

    @Override protected void onDestroy() {
        soundPool.release();
        super.onDestroy();
    }
}
