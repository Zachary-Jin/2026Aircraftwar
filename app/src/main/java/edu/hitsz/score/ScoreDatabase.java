package edu.hitsz.score;

import android.content.Context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 成绩存储的统一入口：全进程只建一个 DAO，数据库操作统一放到 IO 线程，
 * 避免在主线程读写 SQLite（Room 与手写 SQLite 都有这条约束）。
 */
public final class ScoreDatabase {

    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private static ScoreDatabase instance;
    private final ScoreDao dao;

    private ScoreDatabase(Context context) {
        dao = new ScoreDao(context);
    }

    public static synchronized ScoreDatabase get(Context context) {
        if (instance == null) {
            instance = new ScoreDatabase(context.getApplicationContext());
        }
        return instance;
    }

    public ScoreDao scores() {
        return dao;
    }
}
