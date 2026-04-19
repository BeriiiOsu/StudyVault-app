package com.beriii.studyvault.view.custom;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;


public class DrawingCanvasView extends View {

    public static class Stroke {
        final Path path;
        final int color;
        final float strokeWidth;
        final boolean dot;
        final float cx, cy;
        Stroke(Path path, int color, float strokeWidth) {
            this(path, color, strokeWidth, false, 0f, 0f);
        }
        Stroke(Path path, int color, float strokeWidth, boolean dot, float cx, float cy) {
            this.path = path;
            this.color = color;
            this.strokeWidth = strokeWidth;
            this.dot = dot;
            this.cx = cx;
            this.cy = cy;
        }
    }

    private static final float MIN_STEP_PX = 1.5f;
    private static final float TAP_RADIUS_PX = 6f;

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Stroke> completed = new ArrayList<>();
    private final List<Stroke> redoStack = new ArrayList<>();
    private Path activePath;
    private int currentColor = Color.BLACK;
    private float currentStroke = 8f;
    private float lastX, lastY;
    private float downX, downY;
    private boolean movedBeyondTap;

    public DrawingCanvasView(Context ctx) { this(ctx, null); }
    public DrawingCanvasView(Context ctx, @Nullable AttributeSet attrs) { this(ctx, attrs, 0); }
    public DrawingCanvasView(Context ctx, @Nullable AttributeSet attrs, int defStyle) {
        super(ctx, attrs, defStyle);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        dotPaint.setStyle(Paint.Style.FILL);
        setBackgroundColor(Color.WHITE);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setStrokeColor(int color) { this.currentColor = color; }
    public void setStrokeWidth(float w)   { this.currentStroke = w; }
    public int getStrokeColor()           { return currentColor; }
    public float getStrokeWidthPx()       { return currentStroke; }

    public boolean canUndo() { return !completed.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }

    public void undo() {
        if (completed.isEmpty()) return;
        redoStack.add(completed.remove(completed.size() - 1));
        invalidate();
    }

    public void redo() {
        if (redoStack.isEmpty()) return;
        completed.add(redoStack.remove(redoStack.size() - 1));
        invalidate();
    }

    public void clearAll() {
        completed.clear();
        redoStack.clear();
        activePath = null;
        invalidate();
    }

    public boolean isEmpty() {
        return completed.isEmpty() && activePath == null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (Stroke s : completed) {
            if (s.dot) {
                dotPaint.setColor(s.color);
                canvas.drawCircle(s.cx, s.cy, s.strokeWidth / 2f, dotPaint);
            } else {
                strokePaint.setColor(s.color);
                strokePaint.setStrokeWidth(s.strokeWidth);
                canvas.drawPath(s.path, strokePaint);
            }
        }
        if (activePath != null) {
            strokePaint.setColor(currentColor);
            strokePaint.setStrokeWidth(currentStroke);
            canvas.drawPath(activePath, strokePaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activePath = new Path();
                activePath.moveTo(x, y);
                downX = lastX = x;
                downY = lastY = y;
                movedBeyondTap = false;
                redoStack.clear();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (activePath == null) return true;
                float dx = x - lastX;
                float dy = y - lastY;
                if (Math.abs(dx) >= MIN_STEP_PX || Math.abs(dy) >= MIN_STEP_PX) {
                    activePath.lineTo(x, y);
                    lastX = x;
                    lastY = y;
                    float totalDx = x - downX;
                    float totalDy = y - downY;
                    if (totalDx * totalDx + totalDy * totalDy
                            > TAP_RADIUS_PX * TAP_RADIUS_PX) {
                        movedBeyondTap = true;
                    }
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (activePath == null) return true;
                if (!movedBeyondTap) {
                    completed.add(new Stroke(null, currentColor, currentStroke,
                            true, downX, downY));
                } else {
                    activePath.lineTo(x, y);
                    completed.add(new Stroke(activePath, currentColor, currentStroke));
                }
                activePath = null;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }
    public Bitmap exportBitmap() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(Color.WHITE);
        draw(c);
        return out;
    }
}
