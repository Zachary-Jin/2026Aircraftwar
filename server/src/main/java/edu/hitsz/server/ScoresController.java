package edu.hitsz.server;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/scores")
public class ScoresController {
    public record Submission(UUID runId, String difficulty, String nickname, int score) {}
    public record Entry(String runId, String difficulty, String nickname, int score, long submittedAt) {}
    private static final Set<String> LEVELS = Set.of("EASY", "NORMAL", "HARD");
    private final JdbcTemplate db;

    public ScoresController(JdbcTemplate db) { this.db = db; }

    @PostMapping
    public Entry submit(@RequestBody Submission body) {
        validateLevel(body.difficulty());
        String name = body.nickname() == null ? "" : body.nickname().trim();
        if (body.runId() == null || name.isEmpty() || name.length() > 24 || body.score() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "成绩字段无效");
        }
        String id = body.runId().toString();
        try {
            db.update("INSERT INTO scores(run_id, difficulty, nickname, score, submitted_at) VALUES(?,?,?,?,?)",
                    id, body.difficulty(), name, body.score(), System.currentTimeMillis());
        } catch (DuplicateKeyException duplicate) {
            // 网络可能在服务端写入后断开；重试取回第一次写入的时间和成绩。
        }
        Entry saved = db.queryForObject("SELECT * FROM scores WHERE run_id=?", this::read, id);
        if (saved == null || !saved.difficulty().equals(body.difficulty()) || !saved.nickname().equals(name)
                || saved.score() != body.score()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "同一局已有不同成绩");
        }
        return saved;
    }

    @GetMapping
    public List<Entry> list(@RequestParam("difficulty") String level,
                            @RequestParam(value="page", defaultValue="0") int page,
                            @RequestParam(value="size", defaultValue="50") int size) {
        validateLevel(level);
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return db.query("SELECT * FROM scores WHERE difficulty=? ORDER BY score DESC, submitted_at, run_id LIMIT ? OFFSET ?",
                this::read, level, size, (long) page * size);
    }

    private Entry read(java.sql.ResultSet row, int index) throws java.sql.SQLException {
        return new Entry(row.getString("run_id"), row.getString("difficulty"), row.getString("nickname"),
                row.getInt("score"), row.getLong("submitted_at"));
    }

    private static void validateLevel(String level) {
        if (level == null || !LEVELS.contains(level)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
