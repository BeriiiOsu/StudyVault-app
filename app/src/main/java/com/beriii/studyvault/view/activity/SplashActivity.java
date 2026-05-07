package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.AUTH_PURPOSE;
import static com.beriii.studyvault.utils.DataConstants.AUTH_UNLOCK_APP;
import static com.beriii.studyvault.utils.DataConstants.SPLASH_DELAY_MS;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;

public class SplashActivity extends AppCompatActivity {

    private Handler splashHandler;
    private Runnable splashRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PrefManager.init(this);
        ThemeManager.applyTheme(PrefManager.getInstance().getThemeMode());
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        splashHandler = new Handler(Looper.getMainLooper());
        splashRunnable = () -> {
            if (isFinishing() || isDestroyed()) return;
            Database.getInstance(this);
            if (PrefManager.getInstance().isLockEnabled()) {
                Intent intent = new Intent(this, AuthenticationActivity.class);
                intent.putExtra(AUTH_PURPOSE, AUTH_UNLOCK_APP);
                startActivity(intent);
            } else {
                startActivity(new Intent(this, MainActivity.class));
            }
            finish();
        };
        splashHandler.postDelayed(splashRunnable, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (splashHandler != null && splashRunnable != null) {
            splashHandler.removeCallbacks(splashRunnable);
        }
    }
}