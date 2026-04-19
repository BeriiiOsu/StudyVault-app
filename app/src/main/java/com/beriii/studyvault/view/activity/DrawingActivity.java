package com.beriii.studyvault.view.activity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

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

import java.io.File;
import java.io.FileOutputStream;

public class DrawingActivity extends AppCompatActivity {

    public static final String EXTRA_RESULT_PATH = "drawing_result_path";

    private DrawingCanvasView canvas;
    private AttachmentFileManager fileManager;
    private static final int[] SWATCH_IDS = new int[] {
            R.id.swatchBlack, R.id.swatchRed, R.id.swatchBlue,
            R.id.swatchGreen, R.id.swatchYellow
    };
    private static final int[] STROKE_IDS = new int[] {
            R.id.btnStrokeThin, R.id.btnStrokeMedium, R.id.btnStrokeThick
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

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> confirmExitIfDirty());
        toolbar.setOnMenuItemClickListener(this::onMenuItem);

        wireSwatches();
        wireStrokeSizes();
        View mediumPill = findViewById(R.id.btnStrokeMedium);
        if (mediumPill != null) mediumPill.setSelected(true);
        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override public void handleOnBackPressed() { confirmExitIfDirty(); }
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

    private void wireSwatches() {
        setSwatch(R.id.swatchBlack,  Color.parseColor("#000000"));
        setSwatch(R.id.swatchRed,    Color.parseColor("#E53935"));
        setSwatch(R.id.swatchBlue,   Color.parseColor("#1E88E5"));
        setSwatch(R.id.swatchGreen,  Color.parseColor("#43A047"));
        setSwatch(R.id.swatchYellow, Color.parseColor("#FDD835"));
    }

    private void setSwatch(int viewId, int color) {
        View v = findViewById(viewId);
        if (v != null) {
            v.setOnClickListener(x -> {
                canvas.setStrokeColor(color);
                markSwatchSelected(viewId);
            });
        }
    }
    private void markSwatchSelected(int selectedId) {
        for (int id : SWATCH_IDS) {
            View v = findViewById(id);
            if (v == null) continue;
            android.content.res.ColorStateList tint = v.getBackgroundTintList();
            v.setBackgroundResource(id == selectedId
                    ? R.drawable.bg_color_swatch_selected
                    : R.drawable.bg_color_swatch);
            if (tint != null) v.setBackgroundTintList(tint);
        }
    }

    private void wireStrokeSizes() {
        wireStrokePill(R.id.btnStrokeThin,   5f);
        wireStrokePill(R.id.btnStrokeMedium, 12f);
        wireStrokePill(R.id.btnStrokeThick,  22f);
    }

    private void wireStrokePill(int viewId, float strokeWidthPx) {
        View v = findViewById(viewId);
        if (v == null) return;
        v.setOnClickListener(x -> {
            canvas.setStrokeWidth(strokeWidthPx);
            for (int id : STROKE_IDS) {
                View pill = findViewById(id);
                if (pill != null) pill.setSelected(id == viewId);
            }
        });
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
            File out = fileManager.createEmptyAttachmentFile(
                    AttachmentFileManager.SUBDIR_DRAWINGS, "png");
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
            setResult(RESULT_OK, data);
            runOnUiThread(this::finish);
        });
    }
}
