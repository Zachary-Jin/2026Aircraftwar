package edu.hitsz.application;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import edu.hitsz.aircraftwar.BuildConfig;
import edu.hitsz.aircraftwar.R;
import edu.hitsz.battle.BattleClient;

/**
 * 联机对战页（实验五必做项）：
 * 连接 TCP 对战服务 → 等待配对 → 开局后分数一变化就上报 → 实时显示对手分数 →
 * 双方阵亡后显示最终比分与胜负。
 */
public class BattleActivity extends Activity implements BattleClient.Listener {

    private BaseGame game;
    private BattleClient client;
    private TextView hud;
    private TextView status;
    private Button back;
    private Button retry;
    private volatile boolean started;
    private volatile boolean finished;
    private volatile boolean resumed;
    // 本方血量只在本机产生（服务端不转发），由绘制线程写、主线程读。
    private volatile int localHp = 100;
    private int selfScore;
    private int rivalScore;
    private int sentScore = -1;
    private boolean sentDead;
    private long lastSentAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_battle);
        Screens.insets(this);
        hud = findViewById(R.id.battle_hud);
        status = findViewById(R.id.battle_status);
        back = findViewById(R.id.battle_back);
        retry = findViewById(R.id.battle_retry);
        back.setVisibility(View.GONE);
        back.setOnClickListener(v -> finish());
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(v -> reconnect());
        hud.setText(getString(R.string.battle_hud, 0, 100, 0));
        status.setText(getString(R.string.battle_connecting));

        game = new BaseGame(this, Difficulty.NORMAL, frame -> { });
        game.setShowHud(false);
        game.setScoreListener((score, hp, over) -> {
            localHp = hp;
            reportScore(score, over);
            runOnUiThread(this::refreshHud);
        });
        game.setActive(false);
        FrameLayout container = findViewById(R.id.battle_container);
        container.addView(game, 0, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        client = new BattleClient(BuildConfig.BATTLE_HOST, BuildConfig.BATTLE_PORT, this);
        client.connect();
    }

    /** 连接失败后重试：关掉旧连接、复位状态、重新建连。 */
    private void reconnect() {
        if (client != null) {
            client.close();
        }
        started = false;
        finished = false;
        sentScore = -1;
        sentDead = false;
        lastSentAt = 0;
        localHp = 100;
        selfScore = 0;
        rivalScore = 0;
        retry.setVisibility(View.GONE);
        status.setVisibility(View.VISIBLE);
        status.setText(getString(R.string.battle_connecting));
        hud.setText(getString(R.string.battle_hud, 0, 100, 0));
        game.setActive(false);
        client = new BattleClient(BuildConfig.BATTLE_HOST, BuildConfig.BATTLE_PORT, this);
        client.connect();
    }

    /**
     * 分数每跨过一档就上报，200 毫秒合并一次，避免每帧都发；阵亡立刻上报一次。
     * 回调在绘制线程执行，写 socket 本身是线程安全的。
     */
    private synchronized void reportScore(int score, boolean over) {
        if (!started || finished) {
            return;
        }
        if (over) {
            if (!sentDead) {
                sentDead = true;
                client.sendDead(score);
            }
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (score == sentScore || now - lastSentAt < 200) {
            return;
        }
        sentScore = score;
        lastSentAt = now;
        client.sendScore(score);
    }

    private void refreshHud() {
        if (safe()) {
            hud.setText(getString(R.string.battle_hud, selfScore, localHp, rivalScore));
        }
    }

    @Override
    public void onStatus(String text) {
        if (safe()) {
            status.setText(text);
        }
    }

    @Override
    public void onFailed(String message) {
        if (!safe() || finished) {
            return;
        }
        status.setVisibility(View.VISIBLE);
        status.setText(message);
        if (started) {
            finished = true;
            started = false;
            game.setActive(false);
            back.setVisibility(View.VISIBLE);
            return;
        }
        retry.setVisibility(View.VISIBLE);
    }

    @Override
    public void onStart(int role) {
        if (!safe()) {
            return;
        }
        started = true;
        retry.setVisibility(View.GONE);
        status.setVisibility(View.GONE);
        if (resumed) {
            game.setActive(true);
        }
    }

    @Override
    public void onState(int self, int rival, boolean selfDead, boolean rivalDead) {
        selfScore = self;
        rivalScore = rival;
        refreshHud();
    }

    @Override
    public void onResult(String outcome, int self, int rival) {
        if (!safe()) {
            return;
        }
        finished = true;
        started = false;
        game.setActive(false);
        selfScore = self;
        rivalScore = rival;
        refreshHud();
        status.setVisibility(View.VISIBLE);
        status.setText(getString(R.string.battle_result, self, rival, outcomeText(outcome)));
        back.setVisibility(View.VISIBLE);
        retry.setVisibility(View.GONE);
    }

    private boolean safe() {
        return !isFinishing() && !isDestroyed();
    }

    private String outcomeText(String outcome) {
        return switch (outcome) {
            case "WIN" -> getString(R.string.battle_win);
            case "LOSE" -> getString(R.string.battle_lose);
            case "DRAW" -> getString(R.string.battle_draw);
            default -> getString(R.string.battle_left);
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (started && !finished) {
            game.setActive(true);
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (started && !finished) {
            game.setActive(false);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (client != null) {
            client.close();
        }
        game.release();
        super.onDestroy();
    }
}
