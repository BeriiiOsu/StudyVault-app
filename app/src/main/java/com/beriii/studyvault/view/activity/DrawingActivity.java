package com.beriii.studyvault.view.activity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.AttachmentFileManager;
import com.beriii.studyvault.view.custom.DrawingCanvasView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;

import java.io.File;
import java.io.FileOutputStream;

public class DrawingActivity extends AppCompatActivity {

    public static final String EXTRA_RESULT_PATH = "drawing_result_path";

    public static final String EXTRA_EDIT_FILE_PATH = "drawing_edit_file_path";

    public static final String EXTRA_EDIT_IN_PLACE = "drawing_edit_in_place";

    private DrawingCanvasView canvas;
    private AttachmentFileManager fileManager;
    private View strokeSizePreview;
    private Slider strokeSizeSlider;
    @Nullable private String editInPlacePath;

    private static final int[] SWATCH_IDS = new int[] {
            R.id.swatchBlack, R.id.swatchRed, R.id.swatchBlue,
            R.id.swatchGreen, R.id.swatchYellow
    };
    private final int[] swatchColors = new int[SWATCH_IDS.length];

    private static final int[] TOOL_IDS = new int[] {
            R.id.toolPen, R.id.toolBrush, R.id.toolHighlighter, R.id.toolEraser
    };

    private static final int[] GRID_IDS = new int[] {
            R.id.gridNone, R.id.gridRuled, R.id.gridSquare, R.id.gridDot
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawing);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        fileManager = new AttachmentFileManager(this);
        canvas = findViewById(R.id.drawingCanvas);
        canvas.setStrokeColor(Color.BLACK);
        canvas.setStrokeWidth(12f);
        canvas.setTool(DrawingCanvasView.Tool.PEN);
        canvas.setGridStyle(DrawingCanvasView.GridStyle.NONE);

        strokeSizeSlider = findViewById(R.id.strokeSizeSlider);
        strokeSizePreview = findViewById(R.id.strokeSizePreview);
        updateStrokeSizePreview(strokeSizeSlider.getValue(), Color.BLACK);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> confirmExitIfDirty());
        toolbar.setOnMenuItemClickListener(this::onMenuItem);

        wireTools();
        wireSwatches();
        wireStrokeSizeSlider();
        wireGridButtons();

        setToolSelected(R.id.toolPen);
        setGridSelected(R.id.gridNone);

        String editPath = getIntent().getStringExtra(EXTRA_EDIT_FILE_PATH);
        boolean editInPlace = getIntent().getBooleanExtra(EXTRA_EDIT_IN_PLACE, false);
        if (editPath != null && !editPath.isEmpty()) {
            loadEditBitmap(editPath);
            if (editInPlace) editInPlacePath = editPath;
            toolbar.setTitle("Edit drawing");
        }

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override public void handleOnBackPressed() { confirmExitIfDirty(); }
                });
    }


    private void wireTools() {
        setupToolClick(R.id.toolPen,         DrawingCanvasView.Tool.PEN);
        setupToolClick(R.id.toolBrush,       DrawingCanvasView.Tool.BRUSH);
        setupToolClick(R.id.toolHighlighter, DrawingCanvasView.Tool.HIGHLIGHTER);
        setupToolClick(R.id.toolEraser,      DrawingCanvasView.Tool.ERASER);
    }

    private void setupToolClick(int viewId, DrawingCanvasView.Tool tool) {
        View v = findViewById(viewId);
        if (v == null) return;
        v.setOnClickListener(x -> {
            canvas.setTool(tool);
            setToolSelected(viewId);
        });
    }

    private void setToolSelected(int selectedId) {
        for (int id : TOOL_IDS) {
            View v = findViewById(id);
            if (v != null) v.setSelected(id == selectedId);
        }
    }


    private void wireSwatches() {
        int[] colors = new int[] {
                Color.parseColor("#000000"),
                Color.parseColor("#E53935"),
                Color.parseColor("#1E88E5"),
                Color.parseColor("#43A047"),
                Color.parseColor("#FDD835"),
        };
        for (int i = 0; i < SWATCH_IDS.length; i++) {
            swatchColors[i] = colors[i];
            setSwatch(SWATCH_IDS[i], colors[i]);
        }
        repaintAllSwatches(-1);
    }

    private void setSwatch(int viewId, int color) {
        View v = findViewById(viewId);
        if (v == null) return;
        v.setOnClickListener(x -> {
            canvas.setStrokeColor(color);
            markSwatchSelected(viewId);
            updateStrokeSizePreview(strokeSizeSlider.getValue(), color);
        });
    }

    private void markSwatchSelected(int selectedId) {
        repaintAllSwatches(selectedId);
    }

    private void repaintAllSwatches(int selectedId) {
        for (int i = 0; i < SWATCH_IDS.length; i++) {
            View v = findViewById(SWATCH_IDS[i]);
            if (v == null) continue;
            boolean selected = SWATCH_IDS[i] == selectedId;
            v.setBackgroundTintList(null);
            v.setBackground(buildSwatchDrawable(swatchColors[i], selected));
        }
    }

    private android.graphics.drawable.Drawable buildSwatchDrawable(int color, boolean selected) {
        float density = getResources().getDisplayMetrics().density;

        GradientDrawable fill = new GradientDrawable();
        fill.setShape(GradientDrawable.OVAL);
        fill.setColor(color);

        if (!selected) {
            fill.setStroke((int) (1 * density), 0xFFAAAAAA);
            return fill;
        }

        GradientDrawable outerDark = new GradientDrawable();
        outerDark.setShape(GradientDrawable.OVAL);
        outerDark.setColor(0x00000000);
        outerDark.setStroke((int) (1 * density), 0xFF1A1A1A);

        GradientDrawable midWhite = new GradientDrawable();
        midWhite.setShape(GradientDrawable.OVAL);
        midWhite.setColor(0x00000000);
        midWhite.setStroke((int) (2 * density), 0xFFFFFFFF);

        int whiteInset = (int) (1 * density);
        int fillInset = (int) (3 * density);

        android.graphics.drawable.LayerDrawable layered =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[] {
                                outerDark, midWhite, fill
                        });
        layered.setLayerInset(0, 0, 0, 0, 0);
        layered.setLayerInset(1, whiteInset, whiteInset, whiteInset, whiteInset);
        layered.setLayerInset(2, fillInset, fillInset, fillInset, fillInset);
        return layered;
    }


    private void wireStrokeSizeSlider() {
        strokeSizeSlider.addOnChangeListener((slider, value, fromUser) -> {
            canvas.setStrokeWidth(value);
            updateStrokeSizePreview(value, canvas.getStrokeColor());
        });
    }

    private void updateStrokeSizePreview(float valuePx, int color) {
        if (strokeSizePreview == null) return;
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        strokeSizePreview.setBackground(dot);
        // Map 1..48 → 6..32dp so the preview always fits visibly inside the container.
        float density = getResources().getDisplayMetrics().density;
        int sizeDp = Math.round(6 + (valuePx - 1f) * (26f / 47f));
        int sizePx = Math.round(sizeDp * density);
        android.view.ViewGroup.LayoutParams lp = strokeSizePreview.getLayoutParams();
        lp.width = sizePx;
        lp.height = sizePx;
        strokeSizePreview.setLayoutParams(lp);
    }


    private void wireGridButtons() {
        setupGridClick(R.id.gridNone,   DrawingCanvasView.GridStyle.NONE);
        setupGridClick(R.id.gridRuled,  DrawingCanvasView.GridStyle.RULED);
        setupGridClick(R.id.gridSquare, DrawingCanvasView.GridStyle.SQUARE);
        setupGridClick(R.id.gridDot,    DrawingCanvasView.GridStyle.DOT);
    }

    private void setupGridClick(int viewId, DrawingCanvasView.GridStyle style) {
        View v = findViewById(viewId);
        if (v == null) return;
        v.setOnClickListener(x -> {
            canvas.setGridStyle(style);
            setGridSelected(viewId);
        });
    }

    private void setGridSelected(int selectedId) {
        for (int id : GRID_IDS) {
            View v = findViewById(id);
            if (v != null) v.setSelected(id == selectedId);
        }
    }


    private void loadEditBitmap(String absolutePath) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            File f = new File(absolutePath);
            if (!f.exists()) return;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeFile(absolutePath, opts);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (bmp != null) bmp.recycle();
                    return;
                }
                canvas.setBackgroundBitmap(bmp);
            });
        });
    }


    private boolean onMenuItem(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_undo) { canvas.undo(); return true; }
        if (id == R.id.action_redo) { canvas.redo(); return true; }
        if (id == R.id.action_clear) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Clear drawing?")
                    .setMessage("All strokes will be removed.")
                    .setPositiveButton("Clear", (d, w) -> canvas.clearAll())
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        if (id == R.id.action_save) {
            saveDrawing();
            return true;
        }
        return false;
    }

    private void confirmExitIfDirty() {
        if (canvas.isEmpty()) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Discard drawing?")
                .setMessage("Your drawing will be lost.")
                .setPositiveButton("Discard", (d, w) -> finish())
                .setNegativeButton("Keep editing", null)
                .show();
    }

    private void saveDrawing() {
        if (canvas.isEmpty()) {
            Toast.makeText(this, "Nothing to save", Toast.LENGTH_SHORT).show();
            return;
        }
        final Bitmap bitmap = canvas.exportBitmap();
        AppExecutors.getInstance().diskIO().execute(() -> {
            File out;
            if (editInPlacePath != null) {
                out = new File(editInPlacePath);
                if (out.getParentFile() != null) out.getParentFile().mkdirs();
            } else {
                out = fileManager.createEmptyAttachmentFile(
                        AttachmentFileManager.SUBDIR_DRAWINGS, "png");
            }
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Failed to save drawing", Toast.LENGTH_SHORT).show());
                bitmap.recycle();
                return;
            }
            bitmap.recycle();
            Intent data = new Intent();
            data.putExtra(EXTRA_RESULT_PATH, out.getAbsolutePath());
            data.putExtra(EXTRA_EDIT_IN_PLACE, editInPlacePath != null);
            setResult(RESULT_OK, data);
            runOnUiThread(this::finish);
        });
    }
}
