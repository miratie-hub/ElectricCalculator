package com.example.electriccalculator.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.electriccalculator.R;

/**
 * One numbered dot of the vertical "Eco stepper" timeline, plus the connecting line above and below it.
 * Place it as the left column of a step row with {@code layout_height="match_parent"} so the line
 * joins up with the next step.
 */
public class StepIndicator extends View {

    public enum State { TODO, DONE, ERROR }

    private static final float DOT_SIZE_DP = 27f;
    private static final float DOT_TOP_DP = 16f;
    private static final float LINE_WIDTH_DP = 3f;
    private static final float RING_DP = 2f;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;
    private final int colorPrimary;
    private final int colorError;

    private final int stepNumber;
    private final boolean showTopLine;
    private boolean showBottomLine;
    private State state = State.TODO;

    public StepIndicator(Context context) {
        this(context, null);
    }

    public StepIndicator(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        colorPrimary = ContextCompat.getColor(context, R.color.eco_primary);
        colorError = ContextCompat.getColor(context, R.color.eco_error);

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.StepIndicator);
        stepNumber = a.getInt(R.styleable.StepIndicator_stepNumber, 1);
        showTopLine = a.getBoolean(R.styleable.StepIndicator_showTopLine, true);
        showBottomLine = a.getBoolean(R.styleable.StepIndicator_showBottomLine, true);
        a.recycle();

        linePaint.setColor(ContextCompat.getColor(context, R.color.eco_outline));
        linePaint.setStrokeWidth(LINE_WIDTH_DP * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(RING_DP * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 13f, getResources().getDisplayMetrics()));

        updateContentDescription();
    }

    public void setState(State newState) {
        if (state != newState) {
            state = newState;
            updateContentDescription();
            invalidate();
        }
    }

    public void setShowBottomLine(boolean show) {
        showBottomLine = show;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = (int) Math.ceil(DOT_SIZE_DP * density);
        int minH = (int) Math.ceil((DOT_TOP_DP + DOT_SIZE_DP) * density);
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(minH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float size = DOT_SIZE_DP * density;
        float cx = getWidth() / 2f;
        float top = DOT_TOP_DP * density;
        float cy = top + size / 2f;
        float r = size / 2f;

        if (showTopLine) {
            canvas.drawLine(cx, 0, cx, top - 2 * density, linePaint);
        }
        if (showBottomLine) {
            canvas.drawLine(cx, top + size + 2 * density, cx, getHeight(), linePaint);
        }

        int color = state == State.ERROR ? colorError : colorPrimary;
        if (state == State.TODO) {
            fillPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, cy, r, fillPaint);
            ringPaint.setColor(color);
            canvas.drawCircle(cx, cy, r - ringPaint.getStrokeWidth() / 2f, ringPaint);
            textPaint.setColor(color);
        } else {
            fillPaint.setColor(color);
            canvas.drawCircle(cx, cy, r, fillPaint);
            textPaint.setColor(0xFFFFFFFF);
        }
        float textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(String.valueOf(stepNumber), cx, textY, textPaint);
    }

    private void updateContentDescription() {
        String suffix = state == State.DONE ? ", done" : state == State.ERROR ? ", needs attention" : "";
        setContentDescription("Step " + stepNumber + suffix);
    }
}
