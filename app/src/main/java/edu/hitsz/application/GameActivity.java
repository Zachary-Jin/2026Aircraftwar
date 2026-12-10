package edu.hitsz.application;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/** 一局的容器：创建 BaseGame，接收终局结果并跳转结算页。音乐与音效由 BaseGame 统一控制。 */
public class GameActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private BaseGame game;
    private BattleFrame.Result pending;
    private boolean resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Difficulty level = Difficulty.valueOf(getIntent().getStringExtra("difficulty"));
        game = new BaseGame(this, level, frame -> main.post(() -> onResult(frame)));
        setContentView(game);
        Screens.insets(this);
    }

    /** 绘制线程只把结算结果交过来，跳页与存储都在主线程完成。 */
    private void onResult(BattleFrame frame) {
        if (isFinishing() || isDestroyed()) return;
        pending = frame.result();
        if (pending != null && resumed) settle();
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
        game.setActive(true);
    }

    @Override protected void onPause() {
        resumed = false;
        game.setActive(false);
        super.onPause();
    }

    @Override protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        game.release();
        super.onDestroy();
    }
}
