CREATE TABLE IF NOT EXISTS scores (
    run_id VARCHAR(36) PRIMARY KEY,
    difficulty VARCHAR(8) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    score INTEGER NOT NULL,
    submitted_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS rank_order ON scores(difficulty, score DESC, submitted_at, run_id);
