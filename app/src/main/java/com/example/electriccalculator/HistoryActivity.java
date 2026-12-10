package com.example.electriccalculator;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityOptionsCompat;

import com.example.electriccalculator.data.BillDatabaseHelper;
import com.example.electriccalculator.data.BillRecord;
import com.example.electriccalculator.ui.BillListAdapter;
import com.example.electriccalculator.ui.ChildActivity;
import com.example.electriccalculator.ui.UiUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Saved Bills: ListView of Month + Final cost. Tap a row to open its details.
 * A delete made on the detail page can be undone from here.
 */
public class HistoryActivity extends ChildActivity {

    private static final int UNDO_DURATION_MS = 6000;

    private BillDatabaseHelper db;
    private BillListAdapter adapter;
    private View hintView;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), this::onDetailResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = BillDatabaseHelper.getInstance(this);
        ListView list = findViewById(R.id.list_bills);
        hintView = findViewById(R.id.tv_history_hint);

        adapter = new BillListAdapter(this, new ArrayList<>());
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.empty));
        list.setOnItemClickListener((parent, row, position, id) -> {
            Intent intent = new Intent(this, DetailActivity.class).putExtra(DetailActivity.EXTRA_BILL_ID, id);
            // The detail page grows out of the tapped row.
            ActivityOptionsCompat options = ActivityOptionsCompat.makeScaleUpAnimation(
                    row, 0, 0, row.getWidth(), row.getHeight());
            detailLauncher.launch(intent, options);
        });
        findViewById(R.id.btn_go_calculator).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload every time so edits from the detail/edit pages are reflected.
        reload();
    }

    private void reload() {
        List<BillRecord> records = db.getAll();
        adapter.clear();
        adapter.addAll(records);
        hintView.setVisibility(records.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onDetailResult(ActivityResult result) {
        if (result.getResultCode() != DetailActivity.RESULT_DELETED || result.getData() == null) {
            return;
        }
        BillRecord deleted = BillRecord.fromBundle(result.getData().getBundleExtra(DetailActivity.EXTRA_DELETED_BILL));
        if (deleted == null) {
            return;
        }
        reload();
        View root = findViewById(R.id.main);
        Snackbar.make(root, getString(R.string.notice_deleted, UiUtils.monthName(this, deleted.getMonth())),
                        Snackbar.LENGTH_LONG)
                .setDuration(UNDO_DURATION_MS) // give enough time to change one's mind
                .setAction(R.string.action_undo, v -> {
                    boolean ok = db.insert(deleted) != -1;
                    reload();
                    Snackbar.make(root, ok ? R.string.notice_restored : R.string.notice_save_failed,
                            Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }
}
