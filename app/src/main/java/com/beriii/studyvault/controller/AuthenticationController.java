package com.beriii.studyvault.controller;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.beriii.studyvault.utils.PrefManager;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class AuthenticationController {
    public interface AuthView {
        void onAuthSuccess();
        void onAuthFailure(String message);
        void onBiometricAvailable(boolean available);
        void onPinSet();
    }
    private AuthView view;

    public void attachView(AuthView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }
    public boolean hasPinSet() {
        return PrefManager.getInstance().getPinHash() != null;
    }

    public void verifyPin(String pin) {
        String hash = hashPin(pin);
        String storedHash = PrefManager.getInstance().getPinHash();
        if (hash != null && hash.equals(storedHash)) {
            if (view != null) view.onAuthSuccess();
        } else {
            if (view != null) view.onAuthFailure("Incorrect PIN");
        }
    }

    public void setPin(String pin) {
        String hash = hashPin(pin);
        PrefManager prefs = PrefManager.getInstance();
        prefs.setPinHash(hash);
        prefs.setLockEnabled(true);
        if (view != null) view.onPinSet();
    }

    public void checkBiometricAvailability(FragmentActivity activity) {
        BiometricManager biometricManager = BiometricManager.from(activity);
        boolean available = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS;
        if (view != null) view.onBiometricAvailable(available);
    }

    public void showBiometricPrompt(FragmentActivity activity) {
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock StudyVault")
                .setSubtitle("Use your fingerprint or face to unlock")
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        if (view != null) view.onAuthSuccess();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // Called on single failed attempt; user can retry
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                            // User chose "Use PIN" - do nothing, they'll use PIN
                        } else {
                            if (view != null) view.onAuthFailure(errString.toString());
                        }
                    }
                });

        biometricPrompt.authenticate(promptInfo);
    }

    private String hashPin(String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(pin.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }
}
