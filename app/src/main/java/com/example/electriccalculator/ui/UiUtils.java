package com.example.electriccalculator.ui;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.electriccalculator.R;
import com.example.electriccalculator.calculator.BillCalculator;
import com.example.electriccalculator.calculator.MoneyFormat;

import java.util.Locale;

/** Small helpers shared by all screens. */
public final class UiUtils {

    private static final int[] BLOCK_COLORS = {
            R.color.block_1, R.color.block_2, R.color.block_3, R.color.block_4
    };

    private static final int[] TIPS = {
            R.string.tip_block_1, R.string.tip_block_2, R.string.tip_block_3, R.string.tip_block_4
    };

    private UiUtils() {
        // Utility class
    }

    /** Month name for an index 0..11, e.g. 2 -> "March". */
    public static String monthName(Context context, int monthIndex) {
        String[] months = context.getResources().getStringArray(R.array.months);
        return (monthIndex >= 0 && monthIndex < months.length) ? months[monthIndex] : "?";
    }

    /** Short upper-case month, e.g. 10 -> "NOV". */
    public static String monthShort(Context context, int monthIndex) {
        String name = monthName(context, monthIndex);
        return name.substring(0, Math.min(3, name.length())).toUpperCase(Locale.getDefault());
    }

    /** Pads the view so its content is not drawn under the system bars or keyboard (edge-to-edge). */
    public static void applySystemBarPadding(View view) {
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    public static void hideKeyboard(Activity activity) {
        View focus = activity.getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }

    /** Short horizontal shake used to draw attention to an invalid field. */
    public static void shake(View view) {
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0, 14, -14, 10, -10, 5, -5, 0)
                .setDuration(450)
                .start();
    }

    @ColorInt
    public static int blockColor(Context context, int blockNumber) {
        int index = Math.max(1, Math.min(BLOCK_COLORS.length, blockNumber)) - 1;
        return ContextCompat.getColor(context, BLOCK_COLORS[index]);
    }

    /** Colours a B1..B4 badge TextView. */
    public static void styleBlockBadge(TextView badge, int blockNumber) {
        Context c = badge.getContext();
        badge.setText(c.getString(R.string.block_badge, blockNumber));
        ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(blockColor(c, blockNumber)));
    }

    /** Fills the container with one row per tariff block used, e.g. B1 200 kWh × 21.8 sen = RM 43.60. */
    public static void bindBreakdown(ViewGroup container, int units) {
        Context c = container.getContext();
        LayoutInflater inflater = LayoutInflater.from(c);
        container.removeAllViews();
        for (BillCalculator.BlockCharge charge : BillCalculator.getBreakdown(units)) {
            BillCalculator.Block block = charge.getBlock();
            View row = inflater.inflate(R.layout.item_breakdown_row, container, false);
            styleBlockBadge(row.findViewById(R.id.row_badge), block.getNumber());
            ((TextView) row.findViewById(R.id.row_range)).setText(
                    c.getString(R.string.breakdown_range, block.getFromKwh(), block.getToKwh()));
            ((TextView) row.findViewById(R.id.row_detail)).setText(
                    c.getString(R.string.breakdown_detail, charge.getUnits(), formatRate(block.getRateSen())));
            ((TextView) row.findViewById(R.id.row_amount)).setText(MoneyFormat.rm(charge.getCharge()));
            container.addView(row);
        }
    }

    /** Energy-saving tip for the highest block the usage reaches. */
    @StringRes
    public static int savingTipFor(int units) {
        return TIPS[BillCalculator.blockFor(units).getNumber() - 1];
    }

    /** e.g. 21.8 -> "21.8". */
    public static String formatRate(double rateSen) {
        return String.format(Locale.US, "%.1f", rateSen);
    }
}
