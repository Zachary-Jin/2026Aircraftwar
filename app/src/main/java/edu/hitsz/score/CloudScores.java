package edu.hitsz.score;

import android.os.Build;
import edu.hitsz.aircraftwar.BuildConfig;
import edu.hitsz.application.Difficulty;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import org.json.*;

public final class CloudScores {
    public static final int PAGE_SIZE = 30;
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient CLIENT = createClient();

    private CloudScores() {}

    private static OkHttpClient createClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(2, TimeUnit.SECONDS).readTimeout(5, TimeUnit.SECONDS)
                .callTimeout(8, TimeUnit.SECONDS).followRedirects(false);
        if ("localhost".equals(HttpUrl.get(BuildConfig.SCORES_URL).host())) {
            builder.proxy(Proxy.NO_PROXY);
            if (BuildConfig.DEBUG && ("ranchu".equals(Build.HARDWARE) || "goldfish".equals(Build.HARDWARE))) {
                builder.dns(host -> {
                    List<InetAddress> routes = new ArrayList<>(Dns.SYSTEM.lookup(host));
                    // 先尝试现有 USB 转发，再尝试模拟器宿主机。HTTPS 始终验证 localhost。
                    if ("localhost".equals(host)) routes.add(InetAddress.getByAddress(new byte[]{10, 0, 2, 2}));
                    return routes;
                });
            }
        }
        return builder.build();
    }

    private static Request.Builder request(String path) {
        return new Request.Builder().url(BuildConfig.SCORES_URL + path);
    }

    /** 在后台用真实健康接口判断云榜能否使用，覆盖网络和证书校验失败。 */
    public static boolean isAvailable() {
        Call call = CLIENT.newCall(request("/health").build());
        call.timeout().timeout(3, TimeUnit.SECONDS);
        try (Response response = call.execute()) {
            return response.isSuccessful()
                    && "up".equals(new JSONObject(response.body().string()).optString("status"));
        } catch (IOException | JSONException unavailable) {
            return false;
        }
    }

    static int submit(ScoreEntry e) throws IOException, JSONException {
        JSONObject body = new JSONObject().put("runId", e.runId).put("difficulty", e.difficulty)
                .put("nickname", e.nickname).put("score", e.score);
        Request post = request("/api/scores").post(RequestBody.create(body.toString(), JSON)).build();
        try (Response response = CLIENT.newCall(post).execute()) {
            return response.code();
        }
    }

    public static List<ScoreEntry> list(Difficulty level, int page) throws IOException, JSONException {
        Request get = request("/api/scores?difficulty=" + level.name() + "&page=" + page + "&size=" + PAGE_SIZE).build();
        try (Response response = CLIENT.newCall(get).execute()) {
            if (!response.isSuccessful()) throw new IOException("云榜查询失败");
            JSONArray rows = new JSONArray(response.body().string());
            List<ScoreEntry> entries = new ArrayList<>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                ScoreEntry e = new ScoreEntry();
                e.runId = row.getString("runId");
                e.nickname = row.getString("nickname");
                e.difficulty = row.getString("difficulty");
                e.score = row.getInt("score");
                e.endedAt = row.getLong("submittedAt");
                e.syncState = ScoreEntry.SYNCED;
                entries.add(e);
            }
            return entries;
        }
    }
}
