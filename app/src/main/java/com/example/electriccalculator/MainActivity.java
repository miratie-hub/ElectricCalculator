package com.example.electriccalculator;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.widget.NestedScrollView;

import com.example.electriccalculator.calculator.MoneyFormat;
import com.example.electriccalculator.data.BillDatabaseHelper;
import com.example.electriccalculator.data.BillRecord;
import com.example.electriccalculator.ui.BillFormController;
import com.example.electriccalculator.ui.HeroCard;
import com.example.electriccalculator.ui.StepIndicator;
import com.example.electriccalculator.ui.UiUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * Main page (Option T "Eco stepper"): hero card with both outputs, how-to card, and the numbered
 * steps 1 Month -> 2 Units -> 3 Rebate -> 4 Calculate -> 5 Breakdown + Save.
 */
public class MainActivity extends AppCompatActivity {

    private static final String STATE_HAS_RESULT = "has_result";
    private static final String STATE_HOWTO_EXPANDED = "howto_expanded";
    private static final String PREFS = "eco_prefs";
    private static final String KEY_HOWTO_AUTO_OPENED = "howto_auto_opened";

    private BillFormController form;
    private BillDatabaseHelper db;
    private HeroCard hero;

    private NestedScrollView scroll;
    private StepIndicator step4, step5;
    private View step5Row, placeholder, cardResult;
    private ViewGroup breakdownRows;
    private TextView tvTotal, tvRebateLabel, tvRebate, tvFinal, tvTip;

    private View cardHowTo, howToSteps, howToChevron;
    private TextView howToTitle;
    private boolean howToExpanded;

    private boolean hasResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        UiUtils.applySystemBarPadding(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        findViewById(R.id.action_bills).setOnClickListener(v -> openHistory());
        findViewById(R.id.action_about).setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class)));

        db = BillDatabaseHelper.getInstance(this);
        hero = new HeroCard(findViewById(R.id.hero));
        form = new BillFormController(findViewById(R.id.form));
        form.setOnInputChangedListener(this::onInputChanged);

        scroll = findViewById(R.id.scroll);
        step4 = findViewById(R.id.step_4);
        step5 = findViewById(R.id.step_5);
        step5Row = findViewById(R.id.step_5_row);
        placeholder = findViewById(R.id.step_5_placeholder);
        cardResult = findViewById(R.id.card_result);
        breakdownRows = findViewById(R.id.breakdown_rows);
        tvTotal = findViewById(R.id.tv_result_total);
        tvRebateLabel = findViewById(R.id.tv_result_rebate_label);
        tvRebate = findViewById(R.id.tv_result_rebate);
        tvFinal = findViewById(R.id.tv_result_final);
        tvTip = findViewById(R.id.tv_tip);

        cardHowTo = findViewById(R.id.card_howto);
        howToSteps = findViewById(R.id.tv_howto_steps);
        howToChevron = findViewById(R.id.iv_howto_chevron);
        howToTitle = findViewById(R.id.tv_howto_title);
        cardHowTo.setOnClickListener(v -> setHowToExpanded(!howToExpanded, true));

        findViewById(R.id.btn_calculate).setOnClickListener(v -> calculate(true, true));
        findViewById(R.id.btn_reset).setOnClickListener(v -> {
            form.reset();
            showPlaceholder();
            scroll.smoothScrollTo(0, 0);
        });
        findViewById(R.id.btn_save).setOnClickListener(v -> save());

        showPlaceholder();
        if (savedInstanceState == null) {
            // Instructions open by themselves the first time the app is used.
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            if (!prefs.getBoolean(KEY_HOWTO_AUTO_OPENED, false)) {
                setHowToExpanded(true, false);
                prefs.edit().putBoolean(KEY_HOWTO_AUTO_OPENED, true).apply();
            }
        } else {
            setHowToExpanded(savedInstanceState.getBoolean(STATE_HOWTO_EXPANDED), false);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HAS_RESULT, hasResult);
        outState.putBoolean(STATE_HOWTO_EXPANDED, howToExpanded);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState); // restores form field values
        if (savedInstanceState.getBoolean(STATE_HAS_RESULT)) {
            calculate(false, false);
        }
    }

    // ---- Calculation ----

    /** Any input change makes a shown result out of date, so go back to the placeholder state. */
    private void onInputChanged() {
        showPlaceholder();
    }

    /**
     * Validates input, computes the bill and shows it on this page.
     * Returns the computed (unsaved) record, or null if the input is invalid.
     */
    @Nullable
    private BillRecord calculate(boolean animate, boolean scrollToResult) {
        Integer units = form.readValidUnits();
        if (units == null) {
            showPlaceholder(); // hero now says "Fix the highlighted field"
            return null;
        }
        BillRecord record = BillRecord.fromInput(form.getMonth(), units, form.getRebatePercent());
        showResult(record, animate);
        UiUtils.hideKeyboard(this);
        if (scrollToResult) {
            scroll.post(() -> scroll.smoothScrollTo(0, step5Row.getTop()));
        }
        return record;
    }

    private void showPlaceholder() {
        hasResult = false;
        hero.showPlaceholder(UiUtils.monthName(this, form.getMonth()),
                getString(form.isShowingError() ? R.string.hero_hint_error : R.string.hero_hint_start));
        placeholder.setVisibility(View.VISIBLE);
        cardResult.setVisibility(View.GONE);
        step4.setState(StepIndicator.State.TODO);
        step5.setState(StepIndicator.State.TODO);
    }

    private void showResult(BillRecord r, boolean animate) {
        hasResult = true;
        hero.showResult(r, UiUtils.monthName(this, r.getMonth()), animate);

        UiUtils.bindBreakdown(breakdownRows, r.getUnits());
        tvTotal.setText(MoneyFormat.rm(r.getTotalCharges()));
        tvRebateLabel.setText(getString(R.string.label_rebate_pct, MoneyFormat.percent(r.getRebatePercent())));
        tvRebate.setText(getString(R.string.minus_amount, MoneyFormat.rm(r.getRebateAmount())));
        tvFinal.setText(MoneyFormat.rm(r.getFinalCost()));
        tvTip.setText(UiUtils.savingTipFor(r.getUnits()));

        placeholder.setVisibility(View.GONE);
        cardResult.setVisibility(View.VISIBLE);
        step4.setState(StepIndicator.State.DONE);
        step5.setState(StepIndicator.State.DONE);
    }

    // ---- Save ----

    /** Recalculates from the current input (so the saved data always matches it) and stores it. */
    private void save() {
        BillRecord record = calculate(false, false);
        if (record == null) {
            return;
        }
        BillRecord existing = db.findByMonth(record.getMonth());
        if (existing == null) {
            insert(record);
            return;
        }
        String month = UiUtils.monthName(this, record.getMonth());
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_duplicate_title, month))
                .setMessage(getString(R.string.dialog_duplicate_message, month))
                .setPositiveButton(R.string.dialog_replace, (d, w) -> replace(existing, record))
                .setNeutralButton(R.string.dialog_keep_both, (d, w) -> insert(record))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void insert(BillRecord record) {
        showSaveResult(db.insert(record) != -1, record.getMonth());
    }

    private void replace(BillRecord existing, BillRecord record) {
        BillRecord updated = existing.updatedWith(record.getMonth(), record.getUnits(), record.getRebatePercent());
        showSaveResult(db.update(updated), record.getMonth());
    }

    private void showSaveResult(boolean ok, int month) {
        View root = findViewById(R.id.main);
        if (ok) {
            Snackbar.make(root, getString(R.string.notice_saved, UiUtils.monthName(this, month)), Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_view, v -> openHistory())
                    .show();
        } else {
            Snackbar.make(root, R.string.notice_save_failed, Snackbar.LENGTH_LONG).show();
        }
    }

    // ---- How-to card ----

    private void setHowToExpanded(boolean expanded, boolean animate) {
        howToExpanded = expanded;
        if (animate) {
            TransitionManager.beginDelayedTransition((ViewGroup) cardHowTo.getParent());
        }
        howToSteps.setVisibility(expanded ? View.VISIBLE : View.GONE);
        howToChevron.setRotation(expanded ? 180f : 0f);
        if (expanded) {
            SpannableString title = new SpannableString(getString(R.string.howto_expanded_title));
            title.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), 0);
            howToTitle.setText(title);
        } else {
            howToTitle.setText(R.string.howto_collapsed);
        }
    }

    private void openHistory() {
        startActivity(new Intent(this, HistoryActivity.class));
    }
}
