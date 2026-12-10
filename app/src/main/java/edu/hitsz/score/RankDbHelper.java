package edu.hitsz.score;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜数据库帮助类，按课件第 15 页 SQLiteOpenHelper 的写法：
 * onCreate() 建表、onUpgrade() 升级、getWritableDatabase() 读写。
 * 数据库文件位于 data/data/edu.hitsz.aircraftwar/databases/rank.db。
 */
public class RankDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "rank.db";
    private static final int DB_VERSION = 1;

    public RankDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** 首次创建数据库时调用，执行建表 SQL。 */
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE IF NOT EXISTS scores ("
                + "runId TEXT PRIMARY KEY,"
                + "difficulty TEXT NOT NULL,"
                + "nickname TEXT NOT NULL,"
                + "score INTEGER NOT NULL,"
                + "endedAt INTEGER NOT NULL,"
                + "endedReason TEXT,"
                + "syncState INTEGER NOT NULL DEFAULT 0)";
        db.execSQL(sql);
        // 榜单的固定排序：同难度按分数降序，同分按结束时间升序。
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rank ON scores(difficulty, score DESC, endedAt, runId)");
    }

    /** 版本号升高时调用。字段变化时在这里补迁移语句。 */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS scores");
        onCreate(db);
    }
}
