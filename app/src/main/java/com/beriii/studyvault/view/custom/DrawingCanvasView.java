package com.beriii.studyvault.view.custom;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class DrawingCanvasView extends View {

    public enum Tool { PEN, BRUSH, HIGHLIGHTER, ERASER }

    public enum GridStyle { NONE, RULED, SQUARE, DOT }

    public static class Stroke {
        final Path path;
        final int color;
        final float strokeWidth;
        final Tool tool;
        final boolean dot;
        final float cx, cy;

        Stroke(Path path, int color, float strokeWidth, Tool tool) {
            this(path, color, strokeWidth, tool, false, 0f, 0f);
        }
        Stroke(Path path, int color, float strokeWidth, Tool tool,
               boolean dot, float cx, float cy) {
            this.path = path;
            this.color = color;
            this.strokeWidth = strokeWidth;
            this.tool = tool;
            this.dot = dot;
            this.cx = cx;
            this.cy = cy;
        }
    }

    private static final float MIN_STEP_PX = 1.5f;
    private static final float TAP_RADIUS_PX = 6f;
    private static final int GRID_COLOR_LIGHT = 0xFFE0E0E0;
    private static final int GRID_COLOR_DOT   = 0xFFBDBDBD;
    private static final float GRID_SPACING_PX = 36f;
    private static final float GRID_RULED_SPACING_PX = 40f;
    private static final float GRID_DOT_RADIUS_PX = 1.2f;

    private final Paint strokePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint      = new Paint();

    private final List<Stroke> completed = new ArrayList<>();
    private final List<Stroke> redoStack = new ArrayList<>();
    private Path activePath;
    private int currentColor = Color.BLACK;
    private float currentStroke = 8f;
    private Tool currentTool = Tool.PEN;
    private GridStyle gridStyle = GridStyle.NONE;
    @Nullable private Bitmap backgroundBitmap;
    private int canvasBackgroundColor = Color.WHITE;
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
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        setBackgroundColor(canvasBackgroundColor);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }


    public void setStrokeColor(int color) { this.currentColor = color; }
    public void setStrokeWidth(float w)   { this.currentStroke = Math.max(1f, w); }
    public void setTool(Tool tool)        { this.currentTool = tool != null ? tool : Tool.PEN; }
    public void setGridStyle(GridStyle g) {
        this.gridStyle = g != null ? g : GridStyle.NONE;
        invalidate();
    }
    public int getStrokeColor()   { return currentColor; }
    public float getStrokeWidthPx() { return currentStroke; }
    public Tool getTool()         { return currentTool; }
    public GridStyle getGridStyle() { return gridStyle; }

    public void setBackgroundBitmap(@Nullable Bitmap bmp) {
        this.backgroundBitmap = bmp;
        invalidate();
    }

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
        backgroundBitmap = null;
        invalidate();
    }

    public boolean isEmpty() {
        return completed.isEmpty() && activePath == null && backgroundBitmap == null;
    }


    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (backgroundBitmap != null) {
            int vw = getWidth();
            int vh = getHeight();
            int bw = backgroundBitmap.getWidth();
            int bh = backgroundBitmap.getHeight();
            float scale = Math.min(vw / (float) bw, vh / (float) bh);
            float drawW = bw * scale;
            float drawH = bh * scale;
            float left = (vw - drawW) / 2f;
            float top = (vh - drawH) / 2f;
            RectF dst = new RectF(left, top, left + drawW, top + drawH);
            canvas.drawBitmap(backgroundBitmap, null, dst, bgPaint);
        }
        drawGrid(canvas);
        for (Stroke s : completed) drawStroke(canvas, s, false);
        if (activePath != null) {
            applyToolPaint(strokePaint, currentTool, currentColor, currentStroke);
            canvas.drawPath(activePath, strokePaint);
            strokePaint.setXfermode(null);
            strokePaint.setAlpha(255);
            strokePaint.setMaskFilter(null);
        }
    }

    private void drawStroke(Canvas canvas, Stroke s, boolean forExport) {
        if (s.dot) {
            applyToolPaint(dotPaint, s.tool, s.color, s.strokeWidth);
            dotPaint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(s.cx, s.cy, s.strokeWidth / 2f, dotPaint);
            dotPaint.setXfermode(null);
            dotPaint.setAlpha(255);
            dotPaint.setMaskFilter(null);
            return;
        }
        applyToolPaint(strokePaint, s.tool, s.color, s.strokeWidth);
        canvas.drawPath(s.path, strokePaint);
        strokePaint.setXfermode(null);
        strokePaint.setAlpha(255);
        strokePaint.setMaskFilter(null);
    }

    private void applyToolPaint(Paint p, Tool tool, int color, float width) {
        p.setStyle(p == dotPaint ? Paint.Style.FILL : Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setXfermode(null);
        p.setMaskFilter(null);
        p.setAlpha(255);
        switch (tool) {
            case BRUSH:
                p.setColor(color);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setMaskFilter(new BlurMaskFilter(Math.max(1f, width * 0.18f),
                        BlurMaskFilter.Blur.NORMAL));
                break;
            case HIGHLIGHTER:
                p.setColor(color);
                p.setStrokeCap(Paint.Cap.SQUARE);
                p.setAlpha(90);
                break;
            case ERASER:
                p.setColor(canvasBackgroundColor);
                p.setStrokeCap(Paint.Cap.ROUND);
                break;
            case PEN:
            default:
                p.setColor(color);
                p.setStrokeCap(Paint.Cap.ROUND);
                break;
        }
    }

    private void drawGrid(Canvas canvas) {
        if (gridStyle == GridStyle.NONE) return;
        int w = getWidth();
        int h = getHeight();
        switch (gridStyle) {
            case RULED:
                gridPaint.setColor(GRID_COLOR_LIGHT);
                gridPaint.setStyle(Paint.Style.STROKE);
                for (float y = GRID_RULED_SPACING_PX; y < h; y += GRID_RULED_SPACING_PX) {
                    canvas.drawLine(0, y, w, y, gridPaint);
                }
                break;
            case SQUARE:
                gridPaint.setColor(GRID_COLOR_LIGHT);
                gridPaint.setStyle(Paint.Style.STROKE);
                for (float x = GRID_SPACING_PX; x < w; x += GRID_SPACING_PX) {
                    canvas.drawLine(x, 0, x, h, gridPaint);
                }
                for (float y = GRID_SPACING_PX; y < h; y += GRID_SPACING_PX) {
                    canvas.drawLine(0, y, w, y, gridPaint);
                }
                break;
            case DOT:
                gridPaint.setColor(GRID_COLOR_DOT);
                gridPaint.setStyle(Paint.Style.FILL);
                for (float y = GRID_SPACING_PX; y < h; y += GRID_SPACING_PX) {
                    for (float x = GRID_SPACING_PX; x < w; x += GRID_SPACING_PX) {
                        canvas.drawCircle(x, y, GRID_DOT_RADIUS_PX, gridPaint);
                    }
                }
                gridPaint.setStyle(Paint.Style.STROKE);
                break;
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
                    completed.add(new Stroke(null, currentColor, currentStroke, currentTool,
                            true, downX, downY));
                } else {
                    activePath.lineTo(x, y);
                    completed.add(new Stroke(activePath, currentColor, currentStroke, currentTool));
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
