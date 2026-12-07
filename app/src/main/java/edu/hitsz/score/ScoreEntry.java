package edu.hitsz.score;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "scores", indices = @Index(value = {"difficulty", "score", "endedAt"}))
public class ScoreEntry {
    @PrimaryKey @NonNull public String runId = "";
    public String difficulty;
    public String nickname;
    public String endedReason;
    public int score;
    public long endedAt;
    public int syncState;
    public static final int PENDING = 0, SYNCED = 1, REJECTED = 2;
}
