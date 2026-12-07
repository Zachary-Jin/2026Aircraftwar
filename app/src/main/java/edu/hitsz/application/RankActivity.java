package edu.hitsz.application;

import android.app.*;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.room.InvalidationTracker;
import java.util.*;
import java.util.concurrent.*;
import edu.hitsz.aircraftwar.R;
import edu.hitsz.score.*;

public class RankActivity extends Activity {
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private ScoreDatabase db;
    private RankAdapter adapter;
    private boolean local = true;
    private Difficulty level;
    private int page, request;
    private TextView status;
    private final InvalidationTracker.Observer observer = new InvalidationTracker.Observer("scores") {
        @Override public void onInvalidated(Set<String> tables) {
            runOnUiThread(() -> { if (local && !isDestroyed() && !isFinishing()) load(); });
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_rank);
        Screens.insets(this);
        String initial = getIntent().getStringExtra("difficulty");
        level = initial == null ? Difficulty.EASY : Difficulty.valueOf(initial);
        db = ScoreDatabase.get(this);
        status = findViewById(R.id.status);
        adapter = new RankAdapter(this::confirmDelete);
        ((ListView) findViewById(R.id.ranks)).setAdapter(adapter);
        Spinner levels = findViewById(R.id.level);
        levels.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{Difficulty.EASY.title, Difficulty.NORMAL.title, Difficulty.HARD.title}));
        levels.setSelection(level.ordinal());
        levels.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                level = Difficulty.values()[pos]; page = 0; load();
            }
            public void onNothingSelected(AdapterView<?> p) {}
        });
        ((RadioGroup) findViewById(R.id.source)).setOnCheckedChangeListener((group, id) -> {
            local = id == R.id.local; page = 0; load();
        });
        findViewById(R.id.previous).setOnClickListener(v -> { if (page > 0) page--; load(); });
        findViewById(R.id.next).setOnClickListener(v -> { page++; load(); });
        findViewById(R.id.refresh).setOnClickListener(v -> { UploadWorker.recover(this, true); load(); });
        ScoreDatabase.IO.execute(() -> db.getInvalidationTracker().addObserver(observer));
    }

    private void load() {
        int current = ++request;
        boolean device = local;
        Difficulty selected = level;
        int index = page;
        adapter.show(Collections.emptyList(), device, 0);
        status.setText("正在读取…");
        findViewById(R.id.pager).setVisibility(device ? View.GONE : View.VISIBLE);
        findViewById(R.id.previous).setEnabled(!device && index > 0);
        findViewById(R.id.next).setEnabled(false);
        Executor io = device ? ScoreDatabase.IO : network;
        io.execute(() -> {
            try {
                List<ScoreEntry> rows = device ? db.scores().list(selected.name()) : CloudScores.list(selected, index);
                runOnUiThread(() -> {
                    if (current != request || isDestroyed()) return;
                    adapter.show(rows, device, device ? 0 : index * CloudScores.PAGE_SIZE);
                    status.setText(rows.isEmpty() ? "暂无成绩" : device ? "共 " + rows.size() + " 条成绩" : "第 " + (index + 1) + " 页");
                    findViewById(R.id.next).setEnabled(!device && rows.size() == CloudScores.PAGE_SIZE);
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (current == request && !isDestroyed()) status.setText(device ? "本地读取失败，请重试" : "云榜连接失败，可查看本地榜或重试");
                });
            }
        });
    }

    private void confirmDelete(ScoreEntry entry) {
        new AlertDialog.Builder(this).setTitle("删除本地成绩")
                .setMessage("删除「" + entry.nickname + "」的 " + entry.score + " 分记录？已上传的云榜成绩会保留。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> ScoreDatabase.IO.execute(() -> db.scores().delete(entry.runId))).show();
    }

    @Override protected void onDestroy() {
        ScoreDatabase.IO.execute(() -> db.getInvalidationTracker().removeObserver(observer));
        request++;
        network.shutdownNow();
        super.onDestroy();
    }
}
