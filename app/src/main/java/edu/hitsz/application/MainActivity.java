package edu.hitsz.application;

import android.app.Activity;
import android.os.Bundle;

public class MainActivity extends Activity {
    private BaseGame game;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = new BaseGame(this, Difficulty.EASY);
        setContentView(game);
    }
    @Override protected void onResume() { super.onResume(); game.setActive(true); }
    @Override protected void onPause() { game.setActive(false); super.onPause(); }
}
