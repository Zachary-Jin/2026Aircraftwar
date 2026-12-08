package edu.hitsz.server;

import java.util.*;
import java.util.concurrent.*;
import org.junit.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.Assert.*;

public class ScoresControllerTest {
    private ScoresController api;

    @Before public void openDatabase() {
        DriverManagerDataSource source = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(source);
        api = new ScoresController(new JdbcTemplate(source));
    }

    @Test public void concurrentRetriesKeepTheOriginalSubmission() throws Exception {
        var submission = new ScoresController.Submission(UUID.randomUUID(), "HARD", "飞行员", 100);
        ExecutorService threads = Executors.newFixedThreadPool(4);
        try {
            List<Future<ScoresController.Entry>> calls = new ArrayList<>();
            for (int i = 0; i < 6; i++) calls.add(threads.submit(() -> api.submit(submission)));
            var original = calls.get(0).get();
            for (var call : calls) assertEquals(original, call.get());
            assertEquals(List.of(original), api.list("HARD", 0, 10));
            assertTrue(api.list("EASY", 0, 10).isEmpty());
            var changed = new ScoresController.Submission(submission.runId(), "HARD", "飞行员", 110);
            assertEquals(409, assertThrows(ResponseStatusException.class,
                    () -> api.submit(changed)).getStatusCode().value());
        } finally { threads.shutdownNow(); }
    }

    @Test public void differentGamesWithTheSameNameRankByScore() {
        var low = api.submit(new ScoresController.Submission(UUID.randomUUID(), "EASY", "同名", 10));
        var high = api.submit(new ScoresController.Submission(UUID.randomUUID(), "EASY", "同名", 20));
        assertEquals(List.of(high), api.list("EASY", 0, 1));
        assertEquals(List.of(low), api.list("EASY", 1, 1));
    }
}
