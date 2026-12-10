package com.example.electriccalculator;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.UnderlineSpan;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.electriccalculator.calculator.BillCalculator;
import com.example.electriccalculator.ui.ChildActivity;
import com.example.electriccalculator.ui.UiUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * About (Variant A): compact profile header, clickable website card, fold-out "How to use",
 * tariff tiles and a copyright footer.
 */
public class AboutActivity extends ChildActivity {

    private static final String STATE_HOWTO_EXPANDED = "howto_expanded";
    private static final int[] STEPS = {
            R.string.about_step_1, R.string.about_step_2, R.string.about_step_3,
            R.string.about_step_4, R.string.about_step_5, R.string.about_step_6};

    private View stepsView, chevron;
    private TextView howToSub;
    private boolean howToExpanded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        findViewById(R.id.profile).setClipToOutline(true); // keep the leaf arc inside the rounded corners

        // Website: shown without "https://", underlined, whole card is the tap target.
        String url = getString(R.string.about_website_url);
        String shown = url.replaceFirst("^https?://", "");
        // Zero-width spaces after each "/" let a long URL wrap at a slash instead of mid-word.
        String wrappable = shown.replace("/", "/​");
        SpannableString underlined = new SpannableString(wrappable);
        underlined.setSpan(new UnderlineSpan(), 0, wrappable.length(), 0);
        ((TextView) findViewById(R.id.tv_website)).setText(underlined);
        View website = findViewById(R.id.card_website);
        website.setContentDescription(getString(R.string.about_website_desc, shown));
        website.setOnClickListener(v -> openUrl(url));

        // How to use (collapsed by default to keep the page short).
        stepsView = findViewById(R.id.about_steps);
        chevron = findViewById(R.id.iv_about_howto_chevron);
        howToSub = findViewById(R.id.tv_about_howto_sub);
        buildSteps((ViewGroup) stepsView);
        findViewById(R.id.card_about_howto).setOnClickListener(v -> setHowToExpanded(!howToExpanded, true));
        setHowToExpanded(savedInstanceState != null && savedInstanceState.getBoolean(STATE_HOWTO_EXPANDED), false);

        buildRateTiles(findViewById(R.id.rates_grid));

        ((TextView) findViewById(R.id.tv_footer)).setText(
                getString(R.string.about_footer, getString(R.string.about_student_name), versionName()));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HOWTO_EXPANDED, howToExpanded);
    }

    private void buildSteps(ViewGroup container) {
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < STEPS.length; i++) {
            View row = inflater.inflate(R.layout.item_about_step, container, false);
            ((TextView) row.findViewById(R.id.step_number)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.step_text)).setText(getText(STEPS[i]));
            container.addView(row);
        }
    }

    /** Two tiles per row, one per tariff block. */
    private void buildRateTiles(LinearLayout grid) {
        LayoutInflater inflater = LayoutInflater.from(this);
        int gap = getResources().getDimensionPixelSize(R.dimen.tile_gap);
        List<BillCalculator.Block> blocks = BillCalculator.getBlocks();
        LinearLayout row = null;
        for (int i = 0; i < blocks.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) rowLp.topMargin = gap;
                grid.addView(row, rowLp);
            }
            BillCalculator.Block b = blocks.get(i);
            View tile = inflater.inflate(R.layout.item_rate_tile, row, false);
            UiUtils.styleBlockBadge(tile.findViewById(R.id.tile_badge), b.getNumber());
            ((TextView) tile.findViewById(R.id.tile_range)).setText(
                    getString(R.string.about_rate_range, b.getFromKwh(), b.getToKwh()));
            ((TextView) tile.findViewById(R.id.tile_rate)).setText(
                    getString(R.string.about_rate_value, UiUtils.formatRate(b.getRateSen())));
            if (i % 2 == 1) {
                ((LinearLayout.LayoutParams) tile.getLayoutParams()).setMarginStart(gap);
            }
            row.addView(tile);
        }
    }

    private void setHowToExpanded(boolean expanded, boolean animate) {
        howToExpanded = expanded;
        if (animate) {
            TransitionManager.beginDelayedTransition(findViewById(R.id.about_content));
        }
        stepsView.setVisibility(expanded ? View.VISIBLE : View.GONE);
        chevron.setRotation(expanded ? 180f : 0f);
        howToSub.setText(expanded ? R.string.about_howto_expanded : R.string.about_howto_collapsed);
    }

    private String versionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return v != null ? v : "1.0";
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0";
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Snackbar.make(findViewById(R.id.main), R.string.about_open_link_failed, Snackbar.LENGTH_SHORT).show();
        }
    }
}
