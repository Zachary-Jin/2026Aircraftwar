package edu.hitsz.score;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.io.IOException;
import org.json.JSONException;

public final class UploadWorker extends Worker {
    public UploadWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }

    public static void schedule(Context context, String id, boolean immediateRetry) {
        // USB 转发只需要本机服务；课堂网络可能无法通过 Android 的公网连通性探测。
        boolean loopback = "localhost".equals(android.net.Uri.parse(edu.hitsz.aircraftwar.BuildConfig.SCORES_URL).getHost());
        NetworkType constraint = loopback || immediateRetry ? NetworkType.NOT_REQUIRED : NetworkType.CONNECTED;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(UploadWorker.class)
                .setInputData(new Data.Builder().putString("runId", id).build())
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(constraint).build())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork("score-" + id,
                immediateRetry ? ExistingWorkPolicy.REPLACE : ExistingWorkPolicy.KEEP, request);
    }

    public static void recover(Context context, boolean immediateRetry) {
        Context app = context.getApplicationContext();
        ScoreDatabase.IO.execute(() -> {
            for (String id : ScoreDatabase.get(app).scores().pending()) schedule(app, id, immediateRetry);
        });
    }

    @NonNull @Override public Result doWork() {
        ScoreDao dao = ScoreDatabase.get(getApplicationContext()).scores();
        ScoreEntry entry = dao.find(getInputData().getString("runId"));
        // 用户可能已经删除记录，或者上一次任务已在本机标记完成。
        if (entry == null || entry.syncState != ScoreEntry.PENDING) return Result.success();
        try {
            int code = CloudScores.submit(entry);
            if (code >= 200 && code < 300) {
                dao.mark(entry.runId, ScoreEntry.SYNCED);
                return Result.success();
            }
            if (code == 400 || code == 409) {
                dao.mark(entry.runId, ScoreEntry.REJECTED);
                return Result.failure();
            }
        } catch (IOException | JSONException unavailable) {
            android.util.Log.i("AircraftScores", "本次上传未完成，将重试", unavailable);
            // 本地成绩已保存。WorkManager 会在网络可用时按退避策略重试。
        }
        return Result.retry();
    }
}
