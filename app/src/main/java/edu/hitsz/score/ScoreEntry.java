package edu.hitsz.score;

/**
 * 一条成绩记录，对应 scores 表的一行。
 * 主键是 runId（一局一个 UUID），昵称与分数相同时靠它区分。
 */
public class ScoreEntry {
    public String runId = "";
    public String difficulty;
    public String nickname;
    public String endedReason;
    public int score;
    public long endedAt;
    public int syncState;
    public static final int PENDING = 0, SYNCED = 1, REJECTED = 2, LOCAL_ONLY = 3;
}
