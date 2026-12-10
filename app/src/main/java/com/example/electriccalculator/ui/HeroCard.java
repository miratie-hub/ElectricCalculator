package com.example.electriccalculator.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import com.example.electriccalculator.R;
import com.example.electriccalculator.calculator.MoneyFormat;
import com.example.electriccalculator.data.BillRecord;

/**
 * Binds layout/view_hero.xml: the green card at the top that shows both outputs.
 * The final cost counts up from the previous value when it changes.
 */
public class HeroCard {

    private static final long COUNT_UP_MS = 650;

    private final Context context;
    private final TextView label, amount, hint, total, rebateLabel, rebate;
    private final View sub;

    private double shownAmount;
    private ValueAnimator animator;

    public HeroCard(View root) {
        context = root.getContext();
        root.setClipToOutline(true); // clip the decorative arc to the rounded corners
        label = root.findViewById(R.id.hero_label);
        amount = root.findViewById(R.id.hero_amount);
        hint = root.findViewById(R.id.hero_hint);
        sub = root.findViewById(R.id.hero_sub);
        total = root.findViewById(R.id.hero_total);
        rebateLabel = root.findViewById(R.id.hero_rebate_label);
        rebate = root.findViewById(R.id.hero_rebate);
    }

    /** Before a valid calculation: muted RM 0.00 and a hint telling the user what to do. */
    public void showPlaceholder(String monthName, CharSequence hintText) {
        cancelAnimation();
        shownAmount = 0;
        label.setText(context.getString(R.string.hero_label_estimate, monthName));
        amount.setText(MoneyFormat.rm(0));
        amount.setAlpha(0.55f);
        hint.setText(hintText);
        hint.setVisibility(View.VISIBLE);
        sub.setVisibility(View.GONE);
    }

    /** Shows the final cost (large), total charges and rebate. */
    public void showResult(BillRecord r, String monthName, boolean animate) {
        label.setText(context.getString(R.string.hero_label_final, monthName));
        amount.setAlpha(1f);
        hint.setVisibility(View.GONE);
        sub.setVisibility(View.VISIBLE);
        total.setText(MoneyFormat.rm(r.getTotalCharges()));
        rebateLabel.setText(context.getString(R.string.hero_rebate_label, MoneyFormat.percent(r.getRebatePercent())));
        rebate.setText(context.getString(R.string.minus_amount, MoneyFormat.rm(r.getRebateAmount())));
        animateAmountTo(r.getFinalCost(), animate);
    }

    private void animateAmountTo(double target, boolean animate) {
        cancelAnimation();
        if (!animate || shownAmount == target) {
            shownAmount = target;
            amount.setText(MoneyFormat.rm(target));
            return;
        }
        double from = shownAmount;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(COUNT_UP_MS);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            double value = from + (target - from) * (float) a.getAnimatedValue();
            amount.setText(MoneyFormat.rm(value));
        });
        animator.start();
        shownAmount = target;
        // Screen readers get the final value straight away.
        amount.setContentDescription(MoneyFormat.rm(target));
    }

    private void cancelAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        amount.setContentDescription(null);
    }
}
