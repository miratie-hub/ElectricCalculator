package com.example.electriccalculator.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.electriccalculator.R;
import com.example.electriccalculator.calculator.BillCalculator;
import com.example.electriccalculator.calculator.MoneyFormat;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Binds and validates the shared input form (layout/view_bill_form.xml): steps 1-3 of the stepper
 * (month dropdown, kWh field with a live tariff-block notice, rebate slider).
 */
public class BillFormController {

    private static final int[] TICK_IDS = {
            R.id.tick_0, R.id.tick_1, R.id.tick_2, R.id.tick_3, R.id.tick_4, R.id.tick_5
    };

    private final Context context;
    private final List<String> months;
    private final MaterialAutoCompleteTextView monthField;
    private final TextInputLayout tilUnits;
    private final TextInputEditText etUnits;
    private final TextView blockNotice;
    private final Slider sliderRebate;
    private final TextView tvRebateValue;
    private final ViewGroup ticks;
    private final StepIndicator step1, step2, step3;

    private boolean showingError;
    @Nullable
    private Runnable onInputChanged;

    public BillFormController(View root) {
        context = root.getContext();
        months = Arrays.asList(context.getResources().getStringArray(R.array.months));
        monthField = root.findViewById(R.id.actv_month);
        tilUnits = root.findViewById(R.id.til_units);
        etUnits = root.findViewById(R.id.et_units);
        blockNotice = root.findViewById(R.id.tv_block_notice);
        sliderRebate = root.findViewById(R.id.slider_rebate);
        tvRebateValue = root.findViewById(R.id.tv_rebate_value);
        ticks = root.findViewById(R.id.rebate_ticks);
        step1 = root.findViewById(R.id.step_1);
        step2 = root.findViewById(R.id.step_2);
        step3 = root.findViewById(R.id.step_3);

        setMonth(Calendar.getInstance().get(Calendar.MONTH));
        updateRebateLabel(sliderRebate.getValue());

        monthField.addTextChangedListener(new SimpleWatcher(this::notifyChanged));
        etUnits.addTextChangedListener(new SimpleWatcher(() -> {
            clearError();
            updateBlockNotice();
            notifyChanged();
        }));
        sliderRebate.addOnChangeListener((slider, value, fromUser) -> {
            updateRebateLabel(value);
            if (fromUser) {
                slider.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); // tick at each 0.5% step
            }
            notifyChanged();
        });
        // The labels row is laid out after the slider, so both sizes are known here.
        ticks.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> alignTickLabels());
        updateStepStates();
    }

    /** Called whenever any input changes. */
    public void setOnInputChangedListener(@Nullable Runnable listener) {
        onInputChanged = listener;
    }

    /** Selected month index, 0 = January. */
    public int getMonth() {
        CharSequence text = monthField.getText();
        int index = text == null ? -1 : months.indexOf(text.toString());
        return Math.max(0, index);
    }

    public double getRebatePercent() {
        return sliderRebate.getValue();
    }

    /** Whether the kWh field currently has any text (used for the step dots). */
    public boolean hasUnitsText() {
        CharSequence text = etUnits.getText();
        return text != null && !text.toString().trim().isEmpty();
    }

    /** Returns the units if valid, without showing any error. */
    @Nullable
    public Integer peekValidUnits() {
        CharSequence text = etUnits.getText();
        try {
            int units = Integer.parseInt(text == null ? "" : text.toString().trim());
            return BillCalculator.isValidUnits(units) ? units : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Validates the kWh field. If invalid: shows the error under the field, turns step 2 red,
     * shakes the field and returns null.
     */
    @Nullable
    public Integer readValidUnits() {
        CharSequence text = etUnits.getText();
        String raw = text == null ? "" : text.toString().trim();
        if (TextUtils.isEmpty(raw)) {
            return fail(context.getString(R.string.error_units_required));
        }
        int units;
        try {
            units = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fail(context.getString(R.string.error_units_invalid));
        }
        if (!BillCalculator.isValidUnits(units)) {
            return fail(context.getString(R.string.error_units_range,
                    BillCalculator.MIN_UNITS, BillCalculator.MAX_UNITS));
        }
        clearError();
        return units;
    }

    public boolean isShowingError() {
        return showingError;
    }

    public void setValues(int month, int units, double rebatePercent) {
        setMonth(month);
        etUnits.setText(String.valueOf(units));
        sliderRebate.setValue(snapToStep((float) rebatePercent));
    }

    public void reset() {
        setMonth(Calendar.getInstance().get(Calendar.MONTH));
        etUnits.setText(null);
        clearError();
        sliderRebate.setValue(sliderRebate.getValueFrom());
    }

    /** Whether the timeline line continues below step 3 (true on the main page, false on Edit). */
    public void setContinuesAfterRebate(boolean continues) {
        step3.setShowBottomLine(continues);
    }

    private void setMonth(int index) {
        monthField.setText(months.get(Math.max(0, Math.min(months.size() - 1, index))), false);
    }

    @Nullable
    private Integer fail(String message) {
        showingError = true;
        tilUnits.setError(message);
        etUnits.requestFocus();
        UiUtils.shake(tilUnits);
        updateStepStates();
        return null;
    }

    private void clearError() {
        if (showingError || tilUnits.getError() != null) {
            showingError = false;
            tilUnits.setError(null);
        }
        updateStepStates();
    }

    private void updateStepStates() {
        step1.setState(StepIndicator.State.DONE);
        if (showingError) {
            step2.setState(StepIndicator.State.ERROR);
        } else {
            step2.setState(hasUnitsText() ? StepIndicator.State.DONE : StepIndicator.State.TODO);
        }
        step3.setState(hasUnitsText() ? StepIndicator.State.DONE : StepIndicator.State.TODO);
    }

    /** Live notice: which tariff block the typed usage reaches. */
    private void updateBlockNotice() {
        Integer units = peekValidUnits();
        if (units == null) {
            blockNotice.setVisibility(View.GONE);
            return;
        }
        BillCalculator.Block block = BillCalculator.blockFor(units);
        blockNotice.setText(context.getString(R.string.notice_block,
                block.getFromKwh(), block.getToKwh(), UiUtils.formatRate(block.getRateSen())));
        blockNotice.setVisibility(View.VISIBLE);
    }

    private void updateRebateLabel(float value) {
        tvRebateValue.setText(MoneyFormat.percent(value));
    }

    /** Centres each 0%..5% label under its tick on the slider track. */
    private void alignTickLabels() {
        int trackWidth = sliderRebate.getTrackWidth();
        if (trackWidth <= 0) return;
        float trackStart = sliderRebate.getLeft() - ticks.getLeft() + sliderRebate.getTrackSidePadding();
        for (int i = 0; i < TICK_IDS.length; i++) {
            View label = ticks.findViewById(TICK_IDS[i]);
            float centre = trackStart + trackWidth * i / (float) (TICK_IDS.length - 1);
            label.setTranslationX(centre - label.getWidth() / 2f);
        }
    }

    /** Slider throws if the value is not on a step, so round to the nearest step within range. */
    private float snapToStep(float value) {
        float step = sliderRebate.getStepSize();
        float snapped = Math.round(value / step) * step;
        return Math.max(sliderRebate.getValueFrom(), Math.min(sliderRebate.getValueTo(), snapped));
    }

    private void notifyChanged() {
        if (onInputChanged != null) {
            onInputChanged.run();
        }
    }

    /** TextWatcher that only cares about afterTextChanged. */
    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable action;

        SimpleWatcher(Runnable action) {
            this.action = action;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            action.run();
        }
    }
}
