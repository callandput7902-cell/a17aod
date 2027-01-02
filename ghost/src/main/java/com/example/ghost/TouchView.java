package com.example.ghost;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PointF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

class TouchView extends View {
    private static final int COLS = 8, ROWS = 16;
    private static final long WAIT = 3000, DURATION = 60000;

    private final boolean ghost;
    private final long start = SystemClock.elapsedRealtime();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<PointF> points = new ArrayList<>();
    private final boolean[] filled = new boolean[COLS * ROWS];
    private int count, done;

    TouchView(Context context, boolean ghost) {
        super(context);
        this.ghost = ghost;
        setBackgroundColor(Color.BLACK);
    }

    private long elapsed() {
        return SystemClock.elapsedRealtime() - start;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (ghost) {
            long t = elapsed();
            if (t < WAIT || t > WAIT + DURATION) return true;
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex();
                count++;
                points.add(new PointF(e.getX(i), e.getY(i)));
            }
        } else {
            for (int h = 0; h < e.getHistorySize(); h++) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    fill(e.getHistoricalX(i, h), e.getHistoricalY(i, h));
                }
            }
            for (int i = 0; i < e.getPointerCount(); i++) fill(e.getX(i), e.getY(i));
        }
        invalidate();
        return true;
    }

    private void fill(float x, float y) {
        int c = (int) (x * COLS / getWidth()), r = (int) (y * ROWS / getHeight());
        if (c < 0 || c >= COLS || r < 0 || r >= ROWS || filled[r * COLS + c]) return;
        filled[r * COLS + c] = true;
        done++;
    }

    private void text(Canvas canvas, String s, float line) {
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(18 * getResources().getDisplayMetrics().scaledDensity);
        canvas.drawText(s, getWidth() / 2f, getHeight() / 2f + line * paint.getTextSize() * 1.6f, paint);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (ghost) {
            paint.setColor(Color.RED);
            float radius = 10 * getResources().getDisplayMetrics().density;
            for (PointF p : points) canvas.drawCircle(p.x, p.y, radius, paint);
            long t = elapsed();
            if (t < WAIT) {
                text(canvas, "화면에서 손을 떼세요 " + ((WAIT - t) / 1000 + 1), 0);
                postInvalidateDelayed(200);
            } else if (t < WAIT + DURATION) {
                text(canvas, "검사 중 " + ((WAIT + DURATION - t) / 1000 + 1) + "초", 0);
                text(canvas, "감지된 터치: " + count, 1);
                postInvalidateDelayed(200);
            } else {
                text(canvas, "검사 완료 · 감지된 터치: " + count, 0);
                text(canvas, count == 0 ? "이번 검사에서는 감지되지 않았어요"
                        : "손대지 않았다면 고스트터치 의심", 1);
            }
        } else {
            float w = getWidth() / (float) COLS, h = getHeight() / (float) ROWS;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    paint.setColor(filled[r * COLS + c] ? 0xFF2E7D32 : 0xFF333333);
                    canvas.drawRect(c * w + 2, r * h + 2, (c + 1) * w - 2, (r + 1) * h - 2, paint);
                }
            }
            text(canvas, "칠한 칸 " + done + " / " + (COLS * ROWS), 0);
        }
    }
}
