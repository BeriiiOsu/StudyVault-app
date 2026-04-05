package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.AUTH_CHANGE_PIN;
import static com.beriii.studyvault.utils.DataConstants.AUTH_HIDDEN_NOTES;
import static com.beriii.studyvault.utils.DataConstants.AUTH_SETUP_PIN;
import static com.beriii.studyvault.utils.DataConstants.AUTH_UNLOCK_APP;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_AUTH_PURPOSE;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.AuthenticationController;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.button.MaterialButton;

public class AuthenticationActivity extends AppCompatActivity implements AuthenticationController.AuthView{
    private AuthenticationController controller;
    private StringBuilder pinBuilder = new StringBuilder();
    private View[] dots;
    private TextView tvError;
    private TextView tvAuthTitle;
    private String purpose;
    private String firstPin;
    private boolean isConfirming = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_authentication);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        controller = new AuthenticationController();
        controller.attachView(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        purpose = getIntent().getStringExtra(EXTRA_AUTH_PURPOSE);
        if (purpose == null) purpose = AUTH_UNLOCK_APP;
        tvAuthTitle = findViewById(R.id.tvAuthTitle);
        tvError = findViewById(R.id.tvError);
        TextView tvAuthMessage = findViewById(R.id.tvAuthMessage);
        MaterialButton btnUseBiometric = findViewById(R.id.btnUseBiometric);

        dots = new View[]{
                findViewById(R.id.dot1), findViewById(R.id.dot2),
                findViewById(R.id.dot3), findViewById(R.id.dot4)
        };

        if (purpose.equals(AUTH_SETUP_PIN) || purpose.equals(AUTH_CHANGE_PIN)) {
            tvAuthTitle.setText("Set PIN");
            tvAuthMessage.setText("Enter a 4-digit PIN");
            btnUseBiometric.setVisibility(View.GONE);
        } else {
            tvAuthTitle.setText("Enter PIN");
            tvAuthMessage.setText("Enter your PIN to unlock");
            if (PrefManager.getInstance().isBiometricEnabled()) {
                btnUseBiometric.setVisibility(View.VISIBLE);
                controller.checkBiometricAvailability(this);
            } else {
                btnUseBiometric.setVisibility(View.GONE);
            }
        }

        btnUseBiometric.setOnClickListener(v -> controller.showBiometricPrompt(this));

        setupPinPad();

        if (savedInstanceState == null) {
            if ((purpose.equals(AUTH_UNLOCK_APP) || purpose.equals(AUTH_HIDDEN_NOTES))
                    && PrefManager.getInstance().isBiometricEnabled()) {
                controller.showBiometricPrompt(this);
            }
        }
    }

    private void setupPinPad() {
        int[] btnIds = {R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3,
                R.id.btn4, R.id.btn5, R.id.btn6, R.id.btn7,
                R.id.btn8, R.id.btn9};

        for (int id : btnIds) {
            MaterialButton btn = findViewById(id);
            btn.setOnClickListener(v -> {
                if (pinBuilder.length() < 4) {
                    String digit = ((MaterialButton) v).getText().toString();
                    pinBuilder.append(digit);
                    updateDots();
                    if (pinBuilder.length() == 4) {
                        handlePinComplete();
                    }
                }
            });
        }
        findViewById(R.id.btnBackspace).setOnClickListener(v -> {
            if (pinBuilder.length() > 0) {
                pinBuilder.deleteCharAt(pinBuilder.length() - 1);
                updateDots();
                tvError.setVisibility(View.GONE);
            }
        });

        findViewById(R.id.btnBiometric).setVisibility(View.INVISIBLE);
    }

    private void handlePinComplete() {
        String pin = pinBuilder.toString();

        if (purpose.equals(AUTH_SETUP_PIN) || purpose.equals(AUTH_CHANGE_PIN)) {
            if (!isConfirming) {
                firstPin = pin;
                isConfirming = true;
                tvAuthTitle.setText("Confirm PIN");
                pinBuilder.setLength(0);
                updateDots();
            } else {
                if (pin.equals(firstPin)) {
                    controller.setPin(pin);
                } else {
                    tvError.setText("PINs don't match. Try again.");
                    tvError.setVisibility(View.VISIBLE);
                    isConfirming = false;
                    firstPin = null;
                    tvAuthTitle.setText("Set PIN");
                    pinBuilder.setLength(0);
                    updateDots();
                }
            }
        } else {
            controller.verifyPin(pin);
        }
    }

    private void updateDots() {
        for (int i = 0; i < 4; i++) {
            if (i < pinBuilder.length()) {
                dots[i].setBackgroundResource(R.drawable.bg_note_card);
                dots[i].getBackground().setTint(getColor(R.color.black));
            } else {
                dots[i].setBackgroundResource(R.drawable.shape_rounded_rect);
            }
        }
    }

    @Override
    public void onAuthSuccess() {
        if (purpose.equals(AUTH_UNLOCK_APP)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else if (purpose.equals(AUTH_HIDDEN_NOTES)) {
            startActivity(new Intent(this, HiddenNotesActivity.class));
            finish();
        } else {
            setResult(RESULT_OK);
            finish();
        }
    }

    @Override
    public void onAuthFailure(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
        pinBuilder.setLength(0);
        updateDots();
    }

    @Override
    public void onBiometricAvailable(boolean available) {
        MaterialButton btnBio = findViewById(R.id.btnUseBiometric);
        btnBio.setVisibility(available ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onPinSet() {
        if (purpose.equals(AUTH_SETUP_PIN)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else {
            setResult(RESULT_OK);
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        controller.detachView();
    }
}