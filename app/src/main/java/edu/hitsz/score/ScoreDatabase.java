package edu.hitsz.score;

import android.content.Context;
import androidx.room.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = ScoreEntry.class, version = 1, exportSchema = false)
public abstract class ScoreDatabase extends RoomDatabase {
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static ScoreDatabase instance;
    public abstract ScoreDao scores();

    public static synchronized ScoreDatabase get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(), ScoreDatabase.class, "scores.db").build();
        }
        return instance;
    }
}
