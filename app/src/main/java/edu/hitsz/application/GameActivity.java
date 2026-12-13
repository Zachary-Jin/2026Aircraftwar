package edu.hitsz.application;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import edu.hitsz.score.CloudScores;

/** 一局的容器：创建 BaseGame，接收终局结果并跳转结算页。音乐与音效由 BaseGame 统一控制。 */
public class GameActivity extends Activity {
    static final String EXTRA_ONLINE_ROUND = "onlineRound";
    private volatile boolean onlineRound;
    private final Handler main = new Handler(Looper.getMainLooper());
    private BaseGame game;
    private BattleFrame.Result pending;
    private boolean resumed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Difficulty level = Difficulty.valueOf(getIntent().getStringExtra("difficulty"));
        if (getIntent().getBooleanExtra(EXTRA_ONLINE_ROUND, true)) {
            // 首页已判定单机时锁定本局；其他入口在开局时复查，避免沿用过期的在线状态。
            new Thread(() -> onlineRound = CloudScores.isAvailable(), "round-cloud-check").start();
        }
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
                .putExtra(EXTRA_ONLINE_ROUND, onlineRound)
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
