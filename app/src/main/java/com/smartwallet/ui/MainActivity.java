package com.smartwallet.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.smartwallet.R;
import com.smartwallet.security.LockManager;
import com.smartwallet.security.SecurePrefs;
import com.smartwallet.ui.auth.PinLockActivity;
import com.smartwallet.ui.scan.ScanActivity;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Host activity: a bottom-nav-driven NavController over the four core
 * destinations, plus a FAB that launches the receipt scanner.
 *
 * Also enforces the app lock: if a PIN/biometric is configured and the
 * auto-lock window has elapsed, it shows {@link PinLockActivity} on resume.
 * In privacy (locked) mode it sets FLAG_SECURE so the recents thumbnail is
 * blurred.
 */
@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    @Inject LockManager lockManager;
    @Inject SecurePrefs securePrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Blur the recents preview whenever a lock is configured.
        if (securePrefs.isLockEnabled()) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE);
        }

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (host != null) {
            NavController navController = host.getNavController();
            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            NavigationUI.setupWithNavController(bottomNav, navController);
        }

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(this, ScanActivity.class)));

        // Keep exchange rates fresh in the background (daily, online only).
        com.smartwallet.workers.ExchangeRateRefreshWorker.schedule(this);
        com.smartwallet.workers.RecurringMaterializerWorker.schedule(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lockManager.shouldLock()) {
            startActivity(new Intent(this, PinLockActivity.class));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Mark when we left the foreground so the auto-lock timeout can elapse.
        if (!isChangingConfigurations()) {
            lockManager.onAppBackgrounded();
        }
    }
}
