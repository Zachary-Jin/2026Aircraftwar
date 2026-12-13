package edu.hitsz.battle;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 对战客户端（课件实验五第 13、14、15 页）：
 * 联网与收发都在子线程，收到消息后用主线程 Handler 交给页面；报文一行一条 JSON。
 */
public final class BattleClient {

    private static final String TAG = "BattleClient";

    public interface Listener {
        void onStatus(String text);

        void onStart(int role);

        void onState(int self, int rival, boolean selfDead, boolean rivalDead);

        void onResult(String outcome, int self, int rival);

        void onFailed(String message);
    }

    private final String host;
    private final int port;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile boolean closed;

    public BattleClient(String host, int port, Listener listener) {
        this.host = host;
        this.port = port;
        this.listener = listener;
    }

    public void connect() {
        Thread thread = new Thread(this::run, "battle-client");
        thread.setDaemon(true);
        thread.start();
    }

    private void run() {
        status("正在连接对战服务器…");
        Log.i(TAG, "连接 " + host + ":" + port);
        boolean receivedResult = false;
        try (Socket connection = new Socket()) {
            socket = connection;
            if (closed) {
                return;
            }
            connection.connect(new InetSocketAddress(host, port), 5000);
            out = new PrintWriter(
                    new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8), true);
            send("{\"type\":\"JOIN\"}");
            Log.i(TAG, "已连接，发送 JOIN");
            status("已连接，等待对手…");
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                Log.d(TAG, "收到 " + line);
                if (dispatch(line)) {
                    // RESULT 是本局最后一条消息，正常收尾后保留结算页面。
                    receivedResult = true;
                    return;
                }
            }
            notifyListener(() -> listener.onFailed("对战连接已断开"));
        } catch (IOException failure) {
            if (!receivedResult && !closed) {
                Log.e(TAG, "连接或读写出错", failure);
                String message = "对战连接异常：" + failure.getMessage();
                notifyListener(() -> listener.onFailed(message));
            }
        } finally {
            out = null;
            socket = null;
        }
    }

    private boolean dispatch(String line) {
        try {
            JSONObject message = new JSONObject(line);
            switch (message.optString("type")) {
                case "WAIT" -> status("已连接，等待对手…");
                case "START" -> {
                    int role = message.optInt("role", 1);
                    notifyListener(() -> listener.onStart(role));
                }
                case "STATE" -> {
                    int self = message.optInt("self");
                    int rival = message.optInt("rival");
                    boolean selfDead = message.optBoolean("selfDead");
                    boolean rivalDead = message.optBoolean("rivalDead");
                    notifyListener(() -> listener.onState(self, rival, selfDead, rivalDead));
                }
                case "RESULT" -> {
                    String outcome = message.optString("outcome");
                    int self = message.optInt("self");
                    int rival = message.optInt("rival");
                    notifyListener(() -> listener.onResult(outcome, self, rival));
                    return true;
                }
                default -> {
                    // 未知类型直接忽略，便于以后扩展报文。
                }
            }
        } catch (JSONException failure) {
            status("收到无法解析的报文：" + line);
        }
        return false;
    }

    /** 发送本局当前分数，服务端会转给对方。 */
    public void sendScore(int score) {
        send("{\"type\":\"SCORE\",\"score\":" + score + "}");
    }

    /** 本方阵亡，服务端据此判断是否该结算。 */
    public void sendDead(int score) {
        send("{\"type\":\"DEAD\",\"score\":" + score + "}");
    }

    private void send(String line) {
        PrintWriter writer = out;
        if (writer != null) {
            Log.d(TAG, "发送 " + line);
            writer.println(line);
        }
    }

    private void status(String text) {
        notifyListener(() -> listener.onStatus(text));
    }

    private void notifyListener(Runnable callback) {
        main.post(() -> {
            if (!closed) {
                callback.run();
            }
        });
    }

    public void close() {
        closed = true;
        Socket current = socket;
        socket = null;
        out = null;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
                // 已经关闭。
            }
        }
    }
}
