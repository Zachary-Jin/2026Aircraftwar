package edu.hitsz.application;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.TextView;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import edu.hitsz.score.CloudScores;
import edu.hitsz.score.UploadWorker;
import edu.hitsz.aircraftwar.R;

public class MainActivity extends Activity {
    private ScheduledExecutorService cloudChecks;
    private Boolean online;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        Screens.insets(this);
        findViewById(R.id.rank).setOnClickListener(v -> startActivity(new Intent(this, RankActivity.class)
                .putExtra("openCloud", Boolean.TRUE.equals(online))));
        findViewById(R.id.battle).setOnClickListener(v -> startActivity(new Intent(this, BattleActivity.class)));
        Switch music = findViewById(R.id.music);
        music.setChecked(getSharedPreferences("settings", MODE_PRIVATE).getBoolean("music", true));
        music.setOnCheckedChangeListener((button, enabled) ->
                getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("music", enabled).apply());
        findViewById(R.id.easy).setOnClickListener(v -> start(Difficulty.EASY));
        findViewById(R.id.normal).setOnClickListener(v -> start(Difficulty.NORMAL));
        findViewById(R.id.hard).setOnClickListener(v -> start(Difficulty.HARD));
    }

    @Override protected void onStart() {
        super.onStart();
        TextView status = findViewById(R.id.cloud_status);
        status.setText(R.string.cloud_checking);
        online = null;
        ScheduledExecutorService checks = Executors.newSingleThreadScheduledExecutor();
        cloudChecks = checks;
        // 首页保持可操作。离开首页即停查，前一轮的迟到结果也不会改写新页面。
        checks.scheduleWithFixedDelay(() -> {
            boolean available = CloudScores.isAvailable();
            runOnUiThread(() -> {
                if (cloudChecks != checks) return;
                status.setText(available ? R.string.cloud_connected : R.string.cloud_offline);
                if (available && !Boolean.TRUE.equals(online)) UploadWorker.recover(this, true);
                online = available;
            });
        }, 0, 15, TimeUnit.SECONDS);
    }

    @Override protected void onStop() {
        cloudChecks.shutdownNow();
        cloudChecks = null;
        super.onStop();
    }

    private void start(Difficulty difficulty) {
        Intent intent = new Intent(this, GameActivity.class).putExtra("difficulty", difficulty.name());
        if (online != null) intent.putExtra(GameActivity.EXTRA_ONLINE_ROUND, online.booleanValue());
        startActivity(intent);
    }
}
