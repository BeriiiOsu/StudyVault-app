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


        new Handler(Looper.getMainLooper()).postDelayed(() ->{
            Database.getInstance(this);
            if(PrefManager.getInstance().isLockEnabled()){
                Intent intent = new Intent(this, AuthenticationActivity.class);
                intent.putExtra(AUTH_PURPOSE, AUTH_UNLOCK_APP);
                startActivity(intent);
            }else{
                startActivity(new Intent(this, MainActivity.class));
            }
            finish();
        }, SPLASH_DELAY_MS);
    }
}