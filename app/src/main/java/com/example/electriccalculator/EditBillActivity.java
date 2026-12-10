package com.example.electriccalculator;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.electriccalculator.calculator.MoneyFormat;
import com.example.electriccalculator.data.BillDatabaseHelper;
import com.example.electriccalculator.data.BillRecord;
import com.example.electriccalculator.ui.BillFormController;
import com.example.electriccalculator.ui.ChildActivity;
import com.google.android.material.snackbar.Snackbar;

/**
 * Edits a saved bill. A live preview shows the new final cost next to the previous one;
 * outputs are recalculated from the edited inputs before saving.
 */
public class EditBillActivity extends ChildActivity {

    public static final String EXTRA_BILL_ID = "extra_bill_id";

    private BillDatabaseHelper db;
    private BillFormController form;
    private BillRecord original;
    private TextView previewNew;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = BillDatabaseHelper.getInstance(this);
        original = db.getById(getIntent().getLongExtra(EXTRA_BILL_ID, -1));
        if (original == null) {
            Toast.makeText(this, R.string.notice_record_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_edit_bill);

        previewNew = findViewById(R.id.tv_preview_new);
        ((TextView) findViewById(R.id.tv_preview_previous)).setText(MoneyFormat.rm(original.getFinalCost()));

        form = new BillFormController(findViewById(R.id.form));
        form.setContinuesAfterRebate(false); // no steps 4/5 on this page
        if (savedInstanceState == null) {
            // On rotation the views restore the user's in-progress edits themselves.
            form.setValues(original.getMonth(), original.getUnits(), original.getRebatePercent());
        }
        form.setOnInputChangedListener(this::updatePreview);
        updatePreview();

        findViewById(R.id.btn_cancel).setOnClickListener(v -> finish());
        findViewById(R.id.btn_update).setOnClickListener(v -> update());
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        updatePreview();
    }

    private void updatePreview() {
        Integer units = form.peekValidUnits();
        if (units == null) {
            previewNew.setText(R.string.preview_invalid);
            previewNew.setTextSize(14);
        } else {
            BillRecord preview = BillRecord.fromInput(form.getMonth(), units, form.getRebatePercent());
            previewNew.setText(MoneyFormat.rm(preview.getFinalCost()));
            previewNew.setTextSize(26);
        }
    }

    private void update() {
        Integer units = form.readValidUnits();
        if (units == null) {
            return;
        }
        BillRecord updated = original.updatedWith(form.getMonth(), units, form.getRebatePercent());
        if (db.update(updated)) {
            setResult(RESULT_OK); // detail page shows "Bill updated"
            finish();
        } else {
            Snackbar.make(findViewById(R.id.main), R.string.notice_update_failed, Snackbar.LENGTH_LONG).show();
        }
    }
}
