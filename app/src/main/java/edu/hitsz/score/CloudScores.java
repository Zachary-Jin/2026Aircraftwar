package edu.hitsz.score;

import edu.hitsz.aircraftwar.BuildConfig;
import edu.hitsz.application.Difficulty;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

public final class CloudScores {
    public static final int PAGE_SIZE = 30;
    private CloudScores() {}

    private static HttpURLConnection open(String path) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(BuildConfig.SCORES_URL + path).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(5000);
        return conn;
    }

    static int submit(ScoreEntry e) throws IOException, JSONException {
        HttpURLConnection conn = open("/api/scores");
        try {
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            JSONObject body = new JSONObject().put("runId", e.runId).put("difficulty", e.difficulty)
                    .put("nickname", e.nickname).put("score", e.score);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            return conn.getResponseCode();
        } finally { conn.disconnect(); }
    }

    public static List<ScoreEntry> list(Difficulty level, int page) throws IOException, JSONException {
        HttpURLConnection conn = open("/api/scores?difficulty=" + level.name() + "&page=" + page + "&size=" + PAGE_SIZE);
        try {
            if (conn.getResponseCode() != 200) throw new IOException("云榜查询失败");
            StringBuilder text = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) text.append(line);
            }
            JSONArray rows = new JSONArray(text.toString());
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
        } finally { conn.disconnect(); }
    }
}
