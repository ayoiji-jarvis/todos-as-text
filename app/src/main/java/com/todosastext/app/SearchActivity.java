package com.todosastext.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class SearchActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final DateTimeFormatter dates = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault());
    private final ResultAdapter adapter = new ResultAdapter();
    private final Runnable runQuery = this::submit;
    private Future<?> pending;
    private int generation;
    private SearchView field;
    private CheckBox history;
    private TextView status;
    private NoteStore store;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.search);
        store = new NoteStore(this);
        field = findViewById(R.id.search_query);
        history = findViewById(R.id.search_history);
        status = findViewById(R.id.search_status);
        findViewById(R.id.search_back).setOnClickListener(v -> finish());
        ListView results = findViewById(R.id.search_results);
        results.setAdapter(adapter);
        results.setOnItemClickListener((parent, view, position, id) -> showNote(adapter.getItem(position)));
        field.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextChange(String query) { schedule(180); return true; }
            @Override public boolean onQueryTextSubmit(String query) { field.clearFocus(); schedule(0); return true; }
        });
        history.setOnCheckedChangeListener((button, checked) -> schedule(0));
        schedule(0);
    }

    @Override protected void onResume() {
        super.onResume();
        if (store.resetTodayIfDue(java.time.ZonedDateTime.now())) schedule(0);
    }

    @Override protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        schedule(0);
    }

    private void schedule(long delay) {
        generation++;
        if (pending != null) pending.cancel(true);
        handler.removeCallbacks(runQuery);
        adapter.replace(Collections.emptyList());
        if (field.getQuery().toString().trim().isEmpty()) {
            status.setText(R.string.search_help);
            status.setVisibility(View.VISIBLE);
            return;
        }
        status.setText(R.string.search_busy);
        status.setVisibility(View.VISIBLE);
        handler.postDelayed(runQuery, delay);
    }

    private void submit() {
        NoteSearch query = new NoteSearch(field.getQuery().toString());
        if (query.isEmpty()) {
            status.setText(R.string.search_help);
            return;
        }
        int request = generation;
        boolean includeHistory = history.isChecked();
        pending = worker.submit(() -> {
            List<NoteStore.SearchHit> hits = store.search(query, includeHistory);
            handler.post(() -> {
                if (request != generation) return;
                adapter.replace(hits);
                status.setText(R.string.search_empty);
                status.setVisibility(hits.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private String versionLabel(NoteStore.SearchHit hit) {
        String version = hit.current ? getString(R.string.current_note)
                : getString(R.string.snapshot_date, dates.format(Instant.ofEpochMilli(hit.captured)));
        return hit.archived ? getString(R.string.archived_result, version) : version;
    }

    private void showNote(NoteStore.SearchHit hit) {
        String body = store.versionBody(hit.id);
        if (body == null) { schedule(0); return; }
        field.clearFocus();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(hit.name + "\n" + versionLabel(hit))
                .setMessage(body).setPositiveButton(android.R.string.ok, null).show();
        ((TextView) dialog.findViewById(android.R.id.message)).setTextIsSelectable(true);
    }

    @Override protected void onDestroy() {
        generation++;
        handler.removeCallbacks(runQuery);
        if (pending != null) pending.cancel(true);
        worker.execute(store::close);
        worker.shutdown();
        super.onDestroy();
    }

    private class ResultAdapter extends BaseAdapter {
        private List<NoteStore.SearchHit> hits = Collections.emptyList();
        void replace(List<NoteStore.SearchHit> next) { hits = next; notifyDataSetChanged(); }
        @Override public int getCount() { return hits.size(); }
        @Override public NoteStore.SearchHit getItem(int position) { return hits.get(position); }
        @Override public long getItemId(int position) { return getItem(position).id; }
        @Override public View getView(int position, View row, ViewGroup parent) {
            if (row == null) row = getLayoutInflater().inflate(R.layout.search_result, parent, false);
            NoteStore.SearchHit hit = getItem(position);
            ((TextView) row.findViewById(R.id.result_name)).setText(hit.name);
            ((TextView) row.findViewById(R.id.result_version)).setText(versionLabel(hit));
            ((TextView) row.findViewById(R.id.result_preview)).setText(hit.preview);
            return row;
        }
    }
}
