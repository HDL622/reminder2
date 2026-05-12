package com.example.reminder2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class StepIndicatorView extends View {

    private int currentStep = 0;
    private int totalSteps = 4;
    private Paint activePaint, completedPaint, inactivePaint, linePaint, textPaint;
    private int accentColor = 0xFFD4956A;
    private int successColor = 0xFF8EAE8B;
    private int inactiveColor = 0xFFD5CEC8;

    public StepIndicatorView(Context context) {
        super(context);
        init();
    }

    public StepIndicatorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public StepIndicatorView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        activePaint.setColor(accentColor);
        activePaint.setStyle(Paint.Style.FILL);

        completedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        completedPaint.setColor(successColor);
        completedPaint.setStyle(Paint.Style.FILL);

        inactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        inactivePaint.setColor(inactiveColor);
        inactivePaint.setStyle(Paint.Style.FILL);

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(Paint.Style.STROKE);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextSize(36f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setCurrentStep(int step) {
        this.currentStep = step;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float radius = Math.min(w, h) * 0.15f;
        float cy = h / 2f;
        float stepWidth = w / (float) totalSteps;

        for (int i = 0; i < totalSteps; i++) {
            float cx = stepWidth * i + stepWidth / 2f;

            // Draw connecting line
            if (i < totalSteps - 1) {
                float nextCx = stepWidth * (i + 1) + stepWidth / 2f;
                linePaint.setColor(i < currentStep ? successColor : inactiveColor);
                canvas.drawLine(cx + radius, cy, nextCx - radius, cy, linePaint);
            }

            // Draw circle
            Paint circlePaint;
            if (i < currentStep) circlePaint = completedPaint;
            else if (i == currentStep) circlePaint = activePaint;
            else circlePaint = inactivePaint;
            canvas.drawCircle(cx, cy, radius, circlePaint);

            // Draw number
            String num = String.valueOf(i + 1);
            float textY = cy - (textPaint.descent() + textPaint.ascent()) / 2;
            canvas.drawText(num, cx, textY, textPaint);
        }
    }
}
