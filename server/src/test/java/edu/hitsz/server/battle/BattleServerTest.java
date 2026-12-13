package edu.hitsz.server.battle;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 用两个真实 socket 验证对战服务：配对、转发分数、双方阵亡结算、掉线通知。
 */
public class BattleServerTest {

    private Socket first;
    private Socket second;
    private BufferedReader firstIn;
    private BufferedReader secondIn;
    private PrintWriter firstOut;
    private PrintWriter secondOut;

    @Before
    public void openSockets() throws IOException {
        BattleServer.start(0);
        int port = BattleServer.port();
        assertTrue("服务端应已监听", port > 0);
        first = connect(port);
        second = connect(port);
        firstIn = reader(first);
        secondIn = reader(second);
        firstOut = writer(first);
        secondOut = writer(second);
    }

    @After
    public void closeSockets() throws IOException {
        if (first != null) {
            first.close();
        }
        if (second != null) {
            second.close();
        }
        BattleServer.stop();
    }

    @Test
    public void pairsPlayersRelaysScoresAndSettles() throws IOException {
        firstOut.println("{\"type\":\"JOIN\"}");
        assertEquals("WAIT", read(firstIn).get("type"));

        secondOut.println("{\"type\":\"JOIN\"}");
        Map<String, Object> startFirst = read(firstIn);
        Map<String, Object> startSecond = read(secondIn);
        assertEquals("START", startFirst.get("type"));
        assertEquals("START", startSecond.get("type"));
        assertEquals(1, number(startFirst, "role"));
        assertEquals(2, number(startSecond, "role"));
        assertEquals("STATE", read(firstIn).get("type"));
        assertEquals("STATE", read(secondIn).get("type"));

        // 玩家一得分：双方都收到实时分数
        firstOut.println("{\"type\":\"SCORE\",\"score\":120}");
        Map<String, Object> scoreFirst = read(firstIn);
        Map<String, Object> scoreSecond = read(secondIn);
        assertEquals(120, number(scoreFirst, "self"));
        assertEquals(0, number(scoreFirst, "rival"));
        assertEquals(120, number(scoreSecond, "rival"));

        // 玩家二反超
        secondOut.println("{\"type\":\"SCORE\",\"score\":200}");
        Map<String, Object> overtake = read(firstIn);
        read(secondIn);
        assertEquals(120, number(overtake, "self"));
        assertEquals(200, number(overtake, "rival"));

        // 只有一方阵亡：广播状态但不出结果
        firstOut.println("{\"type\":\"DEAD\",\"score\":120}");
        Map<String, Object> halfDead = read(firstIn);
        Map<String, Object> rivalView = read(secondIn);
        assertEquals("STATE", halfDead.get("type"));
        assertEquals(Boolean.TRUE, halfDead.get("selfDead"));
        assertEquals(Boolean.TRUE, rivalView.get("rivalDead"));

        // 双方阵亡：先广播一次状态，再下发结算，200 分的一方获胜
        secondOut.println("{\"type\":\"DEAD\",\"score\":200}");
        assertEquals("STATE", read(firstIn).get("type"));
        assertEquals("STATE", read(secondIn).get("type"));
        Map<String, Object> firstResult = read(firstIn);
        Map<String, Object> secondResult = read(secondIn);
        assertEquals("RESULT", firstResult.get("type"));
        assertEquals("LOSE", firstResult.get("outcome"));
        assertEquals(120, number(firstResult, "self"));
        assertEquals(200, number(firstResult, "rival"));
        assertEquals("WIN", secondResult.get("outcome"));
    }

    @Test
    public void singleJoinWaitsWithoutSelfPairing() throws IOException {
        // second 保持连接但不发 JOIN，只有 first 进入匹配
        firstOut.println("{\"type\":\"JOIN\"}");
        assertEquals("WAIT", read(firstIn).get("type"));

        // first 不应收到 START（否则说明它和自己配对了）
        first.setSoTimeout(700);
        try {
            String extra = firstIn.readLine();
            assertTrue("单人 JOIN 不应触发开局，却收到：" + extra, extra == null);
        } catch (java.net.SocketTimeoutException expected) {
            // 预期：700 毫秒内没有多余报文
        }
    }

    @Test
    public void tellsRivalWhenPlayerLeaves() throws IOException {
        firstOut.println("{\"type\":\"JOIN\"}");
        read(firstIn);
        secondOut.println("{\"type\":\"JOIN\"}");
        read(firstIn);
        read(secondIn);
        read(firstIn);
        read(secondIn);

        first.close();
        Map<String, Object> result = read(secondIn);
        assertEquals("RESULT", result.get("type"));
        assertEquals("LEFT", result.get("outcome"));
    }

    private Socket connect(int port) throws IOException {
        Socket socket = new Socket("127.0.0.1", port);
        socket.setSoTimeout(3000);
        return socket;
    }

    private BufferedReader reader(Socket socket) throws IOException {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private PrintWriter writer(Socket socket) throws IOException {
        return new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    private Map<String, Object> read(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        assertTrue("应当收到一条报文", line != null);
        return BattleProtocol.parse(line);
    }

    private int number(Map<String, Object> message, String key) {
        return ((Number) message.get(key)).intValue();
    }
}
