package com.beriii.studyvault.view.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.AttachmentFileManager;
import com.beriii.studyvault.utils.ImageLoader;

import java.io.File;

public class ImagePreviewActivity extends AppCompatActivity {

    public static final String EXTRA_RELATIVE_PATH = "relative_path";

    private static final int PREVIEW_MAX_DIMEN = 2048;

    private ImageView ivPreview;
    private ProgressBar pbLoading;
    private TextView tvError;

    public static Intent newIntent(Context ctx, String relativePath) {
        Intent i = new Intent(ctx, ImagePreviewActivity.class);
        i.putExtra(EXTRA_RELATIVE_PATH, relativePath);
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_preview);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ivPreview = findViewById(R.id.ivPreview);
        pbLoading = findViewById(R.id.pbLoading);
        tvError = findViewById(R.id.tvError);
        ImageButton btnClose = findViewById(R.id.btnClose);

        btnClose.setOnClickListener(v -> finish());
        ivPreview.setOnClickListener(v -> finish());

        String relativePath = getIntent().getStringExtra(EXTRA_RELATIVE_PATH);
        if (relativePath == null || relativePath.isEmpty()) {
            showError();
            return;
        }
        loadBitmapAsync(relativePath);
    }
    private void loadBitmapAsync(String relativePath) {
        AttachmentFileManager fm = new AttachmentFileManager(this);
        File file = fm.resolve(relativePath);

        pbLoading.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
        ivPreview.setImageDrawable(null);

        AppExecutors.getInstance().diskIO().execute(() -> {
            final Bitmap bmp = (file != null && file.exists())
                    ? ImageLoader.decodePreview(file, PREVIEW_MAX_DIMEN)
                    : null;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (bmp != null) bmp.recycle();
                    return;
                }
                pbLoading.setVisibility(View.GONE);
                if (bmp == null) {
                    showError();
                } else {
                    ivPreview.setImageBitmap(bmp);
                }
            });
        });
    }

    private void showError() {
        pbLoading.setVisibility(View.GONE);
        ivPreview.setVisibility(View.GONE);
        tvError.setVisibility(View.VISIBLE);
    }
}
