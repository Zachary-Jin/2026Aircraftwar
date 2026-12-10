package edu.hitsz.score;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DataSetObservable;
import android.database.DataSetObserver;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 成绩数据访问对象（DAO），按课件第 16 页的写法用 SQLiteDatabase 的
 * insert / query / update / delete 完成增删改查，查询结果用 Cursor 遍历后关闭。
 * 页面只依赖本类的方法名，不关心底层存储。
 */
public final class ScoreDao {

    private static final String TABLE = "scores";

    private final RankDbHelper helper;
    private final DataSetObservable changes = new DataSetObservable();

    public ScoreDao(Context context) {
        helper = new RankDbHelper(context.getApplicationContext());
    }

    /** 增：同一局号重复保存时忽略，保证一局只有一条成绩。 */
    public long insert(ScoreEntry entry) {
        ContentValues values = new ContentValues();
        values.put("runId", entry.runId);
        values.put("difficulty", entry.difficulty);
        values.put("nickname", entry.nickname);
        values.put("score", entry.score);
        values.put("endedAt", entry.endedAt);
        values.put("endedReason", entry.endedReason);
        values.put("syncState", entry.syncState);
        long row = helper.getWritableDatabase()
                .insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        if (row != -1) changes.notifyChanged();
        return row;
    }

    /** 查：按难度取榜，排序与云榜一致。 */
    public List<ScoreEntry> list(String difficulty) {
        Cursor cursor = helper.getReadableDatabase().query(TABLE, null,
                "difficulty=?", new String[]{difficulty}, null, null,
                "score DESC, endedAt ASC, runId ASC");
        List<ScoreEntry> rows = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                rows.add(read(cursor));
            }
        } finally {
            cursor.close();
        }
        return rows;
    }

    /** 按局号取一条，上传任务用它确认记录还在。 */
    public ScoreEntry find(String runId) {
        Cursor cursor = helper.getReadableDatabase().query(TABLE, null,
                "runId=?", new String[]{runId}, null, null, null);
        try {
            return cursor.moveToFirst() ? read(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    /** 待上传的局号列表。 */
    public List<String> pending() {
        Cursor cursor = helper.getReadableDatabase().query(TABLE,
                new String[]{"runId"}, "syncState=?", new String[]{String.valueOf(ScoreEntry.PENDING)},
                null, null, "endedAt ASC");
        List<String> ids = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                ids.add(cursor.getString(0));
            }
        } finally {
            cursor.close();
        }
        return ids;
    }

    /** 改：更新同步状态。 */
    public void mark(String runId, int state) {
        ContentValues values = new ContentValues();
        values.put("syncState", state);
        if (helper.getWritableDatabase().update(TABLE, values, "runId=?", new String[]{runId}) > 0) {
            changes.notifyChanged();
        }
    }

    /** 删：按局号删除，同名同分的另一局不受影响。 */
    public void delete(String runId) {
        if (helper.getWritableDatabase().delete(TABLE, "runId=?", new String[]{runId}) > 0) {
            changes.notifyChanged();
        }
    }

    public void registerObserver(DataSetObserver observer) { changes.registerObserver(observer); }
    public void unregisterObserver(DataSetObserver observer) { changes.unregisterObserver(observer); }

    private ScoreEntry read(Cursor cursor) {
        ScoreEntry entry = new ScoreEntry();
        entry.runId = cursor.getString(cursor.getColumnIndexOrThrow("runId"));
        entry.difficulty = cursor.getString(cursor.getColumnIndexOrThrow("difficulty"));
        entry.nickname = cursor.getString(cursor.getColumnIndexOrThrow("nickname"));
        entry.score = cursor.getInt(cursor.getColumnIndexOrThrow("score"));
        entry.endedAt = cursor.getLong(cursor.getColumnIndexOrThrow("endedAt"));
        entry.endedReason = cursor.getString(cursor.getColumnIndexOrThrow("endedReason"));
        entry.syncState = cursor.getInt(cursor.getColumnIndexOrThrow("syncState"));
        return entry;
    }
}
