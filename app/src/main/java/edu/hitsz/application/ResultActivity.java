package edu.hitsz.application;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import edu.hitsz.aircraftwar.R;

public class ResultActivity extends Activity {
    private AudioManager audio;
    private boolean announced;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_result);
        Screens.insets(this);
        Difficulty level = Difficulty.valueOf(getIntent().getStringExtra("difficulty"));
        int score = getIntent().getIntExtra("score", 0);
        ((TextView) findViewById(R.id.result)).setText(level.title + " · 得分 " + score);
        findViewById(R.id.replay).setOnClickListener(v -> {
            startActivity(new Intent(this, GameActivity.class).putExtra("difficulty", level.name()));
            finish();
        });
        findViewById(R.id.menu).setOnClickListener(v -> finish());
        audio = new AudioManager(this);
    }

    @Override protected void onResume() {
        super.onResume();
        audio.resume();
        if (!announced) {
            announced = true;
            audio.play(BattleFrame.Sound.OVER);
        }
    }
    @Override protected void onPause() { audio.pause(); super.onPause(); }
    @Override protected void onDestroy() { audio.release(); super.onDestroy(); }
}
