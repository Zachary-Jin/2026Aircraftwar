package edu.hitsz.score;

import androidx.room.*;
import java.util.List;

@Dao
public interface ScoreDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) long insert(ScoreEntry entry);
    @Query("SELECT * FROM scores WHERE difficulty=:level ORDER BY score DESC, endedAt, runId")
    List<ScoreEntry> list(String level);
    @Query("SELECT * FROM scores WHERE runId=:id") ScoreEntry find(String id);
    @Query("SELECT runId FROM scores WHERE syncState=0") List<String> pending();
    @Query("UPDATE scores SET syncState=:state WHERE runId=:id") void mark(String id, int state);
    @Query("DELETE FROM scores WHERE runId=:id") void delete(String id);
}
