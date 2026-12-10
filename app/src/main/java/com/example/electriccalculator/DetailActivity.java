package com.example.electriccalculator;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.example.electriccalculator.calculator.MoneyFormat;
import com.example.electriccalculator.data.BillDatabaseHelper;
import com.example.electriccalculator.data.BillRecord;
import com.example.electriccalculator.ui.ChildActivity;
import com.example.electriccalculator.ui.HeroCard;
import com.example.electriccalculator.ui.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Date;

/** Shows all details of one saved bill, with Edit and Delete. */
public class DetailActivity extends ChildActivity {

    public static final String EXTRA_BILL_ID = "extra_bill_id";
    /** Bundle of the deleted bill, returned with {@link #RESULT_DELETED} so the list can offer Undo. */
    public static final String EXTRA_DELETED_BILL = "extra_deleted_bill";
    public static final int RESULT_DELETED = RESULT_FIRST_USER;

    private BillDatabaseHelper db;
    private long billId;
    private BillRecord record;
    private HeroCard hero;
    private boolean firstShow = true;

    private TextView month, units, total, rebate, finalCost, savedOn;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Snackbar.make(findViewById(R.id.main), R.string.notice_updated, Snackbar.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        db = BillDatabaseHelper.getInstance(this);
        billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);
        hero = new HeroCard(findViewById(R.id.hero));

        month = bindRow(R.id.row_month, R.drawable.ic_calendar, R.string.label_detail_month);
        units = bindRow(R.id.row_units, R.drawable.ic_bolt, R.string.label_detail_units);
        total = bindRow(R.id.row_total, R.drawable.ic_receipt, R.string.label_detail_total);
        rebate = bindRow(R.id.row_rebate, R.drawable.ic_percent, R.string.label_detail_rebate);
        finalCost = bindRow(R.id.row_final, R.drawable.ic_wallet, R.string.label_detail_final);
        finalCost.setTextColor(ContextCompat.getColor(this, R.color.eco_primary));
        finalCost.setTextSize(17);
        savedOn = findViewById(R.id.tv_saved_on);

        findViewById(R.id.btn_edit).setOnClickListener(v ->
                editLauncher.launch(new Intent(this, EditBillActivity.class)
                        .putExtra(EditBillActivity.EXTRA_BILL_ID, billId)));
        findViewById(R.id.btn_delete).setOnClickListener(v -> confirmDelete());
    }

    private TextView bindRow(int rowId, @DrawableRes int icon, @StringRes int label) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.row_label)).setText(label);
        return row.findViewById(R.id.row_value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload so changes made on the edit page are shown.
        record = db.getById(billId);
        if (record == null) {
            Toast.makeText(this, R.string.notice_record_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        String monthName = UiUtils.monthName(this, record.getMonth());
        hero.showResult(record, monthName, firstShow);
        firstShow = false;

        month.setText(monthName);
        units.setText(getString(R.string.value_units, record.getUnits()));
        total.setText(MoneyFormat.rm(record.getTotalCharges()));
        rebate.setText(getString(R.string.value_rebate,
                MoneyFormat.percent(record.getRebatePercent()), MoneyFormat.rm(record.getRebateAmount())));
        finalCost.setText(MoneyFormat.rm(record.getFinalCost()));
        savedOn.setText(getString(R.string.detail_saved_on,
                DateFormat.getMediumDateFormat(this).format(new Date(record.getCreatedAt()))));
    }

    private void confirmDelete() {
        if (record == null) return;
        Drawable icon = AppCompatResources.getDrawable(this, R.drawable.ic_delete);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(ContextCompat.getColor(this, R.color.eco_error));
        }
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Eco_Dialog_Danger)
                .setIcon(icon)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, UiUtils.monthName(this, record.getMonth())))
                .setPositiveButton(R.string.btn_delete, (d, w) -> delete())
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void delete() {
        if (db.delete(billId)) {
            // The list page shows "Bill deleted · UNDO" and can re-insert this record.
            setResult(RESULT_DELETED, new Intent().putExtra(EXTRA_DELETED_BILL, record.toBundle()));
            finish();
        } else {
            Snackbar.make(findViewById(R.id.main), R.string.notice_delete_failed, Snackbar.LENGTH_LONG).show();
        }
    }
}
