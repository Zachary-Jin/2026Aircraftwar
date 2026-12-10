package edu.hitsz.score;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.File;

/**
 * 排行榜数据库帮助类，按课件第 15 页 SQLiteOpenHelper 的写法：
 * onCreate() 建表、onUpgrade() 升级、getWritableDatabase() 读写。
 * 数据库文件位于 data/data/edu.hitsz.aircraftwar/databases/rank.db。
 */
public class RankDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "rank.db";
    private static final int DB_VERSION = 2;
    private final File legacyFile;

    public RankDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        legacyFile = context.getDatabasePath("scores.db");
    }

    /** 首次创建数据库时调用，执行建表 SQL。 */
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE IF NOT EXISTS scores ("
                + "runId TEXT NOT NULL PRIMARY KEY,"
                + "difficulty TEXT NOT NULL,"
                + "nickname TEXT NOT NULL,"
                + "score INTEGER NOT NULL,"
                + "endedAt INTEGER NOT NULL,"
                + "endedReason TEXT,"
                + "syncState INTEGER NOT NULL DEFAULT 0)";
        db.execSQL(sql);
        // 榜单的固定排序：同难度按分数降序，同分按结束时间升序。
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_rank ON scores(difficulty, score DESC, endedAt, runId)");
        importLegacyScores(db);
    }

    /** 也兼容安装过初版 rank.db 的设备。 */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) importLegacyScores(db);
    }

    // SQLiteOpenHelper 在同一事务中导入并更新版本。中断可以重试，删除的成绩也不会被重新导入。
    private void importLegacyScores(SQLiteDatabase target) {
        if (!legacyFile.isFile()) return;
        try (SQLiteDatabase source = SQLiteDatabase.openDatabase(legacyFile.getPath(), null,
                     SQLiteDatabase.OPEN_READONLY);
             Cursor rows = source.query("scores", null, null, null, null, null, null)) {
            ContentValues values = new ContentValues();
            while (rows.moveToNext()) {
                DatabaseUtils.cursorRowToContentValues(rows, values);
                String[] id = {values.getAsString("runId")};
                if (DatabaseUtils.queryNumEntries(target, "scores", "runId=?", id) == 0) {
                    target.insertOrThrow("scores", null, values);
                }
            }
        }
    }
}
