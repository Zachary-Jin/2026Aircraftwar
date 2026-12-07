package edu.hitsz.application;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import edu.hitsz.aircraftwar.R;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        Screens.insets(this);
        edu.hitsz.score.UploadWorker.recover(this, false);
        findViewById(R.id.rank).setOnClickListener(v -> startActivity(new Intent(this, RankActivity.class)));
        Switch music = findViewById(R.id.music);
        music.setChecked(getSharedPreferences("settings", MODE_PRIVATE).getBoolean("music", true));
        music.setOnCheckedChangeListener((button, enabled) ->
                getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("music", enabled).apply());
        findViewById(R.id.easy).setOnClickListener(v -> start(Difficulty.EASY));
        findViewById(R.id.normal).setOnClickListener(v -> start(Difficulty.NORMAL));
        findViewById(R.id.hard).setOnClickListener(v -> start(Difficulty.HARD));
    }

    private void start(Difficulty difficulty) {
        startActivity(new Intent(this, GameActivity.class).putExtra("difficulty", difficulty.name()));
    }
}
