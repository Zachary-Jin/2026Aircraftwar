package edu.hitsz.application;

import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;
import java.util.function.Consumer;
import edu.hitsz.aircraftwar.R;
import edu.hitsz.score.ScoreEntry;

final class RankAdapter extends BaseAdapter {
    private List<ScoreEntry> entries = Collections.emptyList();
    private final DateFormat format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
    private final Consumer<ScoreEntry> delete;
    private boolean local;
    private int offset;

    RankAdapter(Consumer<ScoreEntry> delete) { this.delete = delete; }

    void show(List<ScoreEntry> entries, boolean local, int offset) {
        this.entries = entries;
        this.local = local;
        this.offset = offset;
        notifyDataSetChanged();
    }
    @Override public int getCount() { return entries.size(); }
    @Override public ScoreEntry getItem(int position) { return entries.get(position); }
    @Override public long getItemId(int position) { return position; }

    @Override public View getView(int position, View row, ViewGroup parent) {
        if (row == null) row = LayoutInflater.from(parent.getContext()).inflate(R.layout.rank_row, parent, false);
        ScoreEntry e = getItem(position);
        int rank = offset + position + 1;
        ((TextView) row.findViewById(R.id.place)).setText(String.valueOf(rank));
        ((TextView) row.findViewById(R.id.name)).setText(e.nickname);
        ((TextView) row.findViewById(R.id.points)).setText(row.getResources().getString(R.string.points, e.score));
        String time = format.format(new Date(e.endedAt));
        if (local) time += switch (e.syncState) {
            case ScoreEntry.LOCAL_ONLY -> " · 仅本地";
            case ScoreEntry.SYNCED -> " · 已同步";
            case ScoreEntry.REJECTED -> " · 提交被拒";
            default -> " · 待同步";
        };
        ((TextView) row.findViewById(R.id.time)).setText(time);
        row.setBackgroundColor(rank == 1 ? 0xffffebbd : Color.WHITE);
        Button remove = row.findViewById(R.id.delete);
        remove.setVisibility(local ? View.VISIBLE : View.GONE);
        remove.setOnClickListener(v -> delete.accept(e));
        return row;
    }
}
