package edu.hitsz.server.battle;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 对战报文：一行一条 JSON（发端 println、收端 readLine），与课件第 10、15 页的约定一致。
 * 客户端 → 服务端：JOIN / SCORE / DEAD
 * 服务端 → 客户端：WAIT / START / STATE / RESULT
 */
public final class BattleProtocol {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private BattleProtocol() {
    }

    public static String waiting() {
        Map<String, Object> message = message("WAIT");
        return write(message);
    }

    public static String start(int role, String matchId) {
        Map<String, Object> message = message("START");
        message.put("role", role);
        message.put("matchId", matchId);
        return write(message);
    }

    public static String state(int self, int rival, boolean selfDead, boolean rivalDead) {
        Map<String, Object> message = message("STATE");
        message.put("self", self);
        message.put("rival", rival);
        message.put("selfDead", selfDead);
        message.put("rivalDead", rivalDead);
        return write(message);
    }

    public static String result(String outcome, int self, int rival) {
        Map<String, Object> message = message("RESULT");
        message.put("outcome", outcome);
        message.put("self", self);
        message.put("rival", rival);
        return write(message);
    }

    public static Map<String, Object> parse(String line) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> message = MAPPER.readValue(line, Map.class);
            return message;
        } catch (JsonProcessingException failure) {
            throw new IllegalArgumentException("报文不是合法 JSON：" + line, failure);
        }
    }

    public static int number(Map<String, Object> message, String key) {
        Object value = message.get(key);
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static Map<String, Object> message(String type) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("type", type);
        return message;
    }

    private static String write(Map<String, Object> message) {
        try {
            return MAPPER.writeValueAsString(message);
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("报文序列化失败", failure);
        }
    }
}
