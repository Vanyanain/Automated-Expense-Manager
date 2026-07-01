package com.smartwallet.ui.auth;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.smartwallet.R;
import com.smartwallet.security.LockManager;
import com.smartwallet.security.SecurePrefs;

import java.util.concurrent.Executor;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Lock screen. Prefers a biometric prompt (if enabled and available) and falls
 * back to a numeric PIN. On success it unlocks the {@link LockManager} and
 * finishes, returning the user to whatever they were doing.
 *
 * Also serves double duty as the "set a PIN" flow when launched with
 * {@link #EXTRA_SET_PIN} = true.
 */
@AndroidEntryPoint
public class PinLockActivity extends AppCompatActivity {

    public static final String EXTRA_SET_PIN = "set_pin";

    @Inject SecurePrefs securePrefs;
    @Inject LockManager lockManager;

    private LinearLayout pinDots;
    private TextView lockStatus;
    private final StringBuilder entered = new StringBuilder();

    private boolean settingPin = false;
    private String firstPinEntry = null;     // for confirm step
    private static final int PIN_LENGTH = 4;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_lock);

        settingPin = getIntent().getBooleanExtra(EXTRA_SET_PIN, false);

        pinDots = findViewById(R.id.pin_dots);
        lockStatus = findViewById(R.id.lock_status);
        lockStatus.setText(settingPin ? R.string.lock_set_pin : R.string.lock_enter_pin);

        buildKeypad();
        renderDots();

        View biometricButton = findViewById(R.id.button_biometric);
        if (!settingPin && securePrefs.isBiometricEnabled() && canUseBiometric()) {
            biometricButton.setVisibility(View.VISIBLE);
            biometricButton.setOnClickListener(v -> showBiometricPrompt());
            showBiometricPrompt(); // offer it immediately
        }
    }

    // ----- keypad -----

    private void buildKeypad() {
        GridLayout keypad = findViewById(R.id.keypad);
        keypad.removeAllViews();
        String[] keys = {"1","2","3","4","5","6","7","8","9","","0","⌫"};
        for (String key : keys) {
            TextView cell = new TextView(this);
            cell.setText(key);
            cell.setTextSize(26f);
            cell.setGravity(Gravity.CENTER);
            cell.setTextColor(ContextCompat.getColor(this, R.color.on_surface));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(84);
            lp.height = dp(84);
            lp.setMargins(dp(8), dp(8), dp(8), dp(8));
            cell.setLayoutParams(lp);
            if (!key.isEmpty()) {
                cell.setClickable(true);
                cell.setOnClickListener(v -> onKey(key));
            }
            keypad.addView(cell);
        }
    }

    private void onKey(String key) {
        if ("⌫".equals(key)) {
            if (entered.length() > 0) entered.deleteCharAt(entered.length() - 1);
        } else if (entered.length() < PIN_LENGTH) {
            entered.append(key);
        }
        renderDots();
        if (entered.length() == PIN_LENGTH) {
            handleComplete();
        }
    }

    private void handleComplete() {
        String pin = entered.toString();
        entered.setLength(0);
        if (settingPin) {
            if (firstPinEntry == null) {
                firstPinEntry = pin;
                lockStatus.setText(R.string.lock_confirm_pin);
                renderDots();
            } else if (firstPinEntry.equals(pin)) {
                securePrefs.setPin(pin);
                lockManager.onUnlocked();
                toast(getString(R.string.lock_pin_set));
                finish();
            } else {
                firstPinEntry = null;
                lockStatus.setText(R.string.lock_set_pin);
                shake();
                renderDots();
            }
        } else {
            if (securePrefs.verifyPin(pin)) {
                lockManager.onUnlocked();
                finish();
            } else {
                lockStatus.setText(R.string.lock_wrong_pin);
                shake();
                renderDots();
            }
        }
    }

    private void renderDots() {
        pinDots.removeAllViews();
        for (int i = 0; i < PIN_LENGTH; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(16), dp(16));
            lp.setMargins(dp(10), 0, dp(10), 0);
            dot.setLayoutParams(lp);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            boolean filled = i < entered.length();
            shape.setColor(filled
                    ? ContextCompat.getColor(this, R.color.primary)
                    : ContextCompat.getColor(this, R.color.outline));
            dot.setBackground(shape);
            pinDots.addView(dot);
        }
    }

    private void shake() {
        pinDots.animate().translationX(24f).setDuration(50)
                .withEndAction(() -> pinDots.animate().translationX(-24f).setDuration(50)
                        .withEndAction(() -> pinDots.animate().translationX(0f).setDuration(50)));
    }

    // ----- biometric -----

    private boolean canUseBiometric() {
        int result = BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void showBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        lockManager.onUnlocked();
                        finish();
                    }
                    // On error/failure we just leave the PIN pad available.
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.lock_biometric_title))
                .setSubtitle(getString(R.string.lock_biometric_subtitle))
                .setNegativeButtonText(getString(R.string.lock_enter_pin))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build();
        prompt.authenticate(info);
    }

    @Override
    public void onBackPressed() {
        // Don't allow backing out of the lock screen (unless setting a PIN).
        if (settingPin) super.onBackPressed();
        else moveTaskToBack(true);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
    private void toast(String m) {
        android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
    }
}
