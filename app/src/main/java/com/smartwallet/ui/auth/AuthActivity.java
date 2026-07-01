package com.smartwallet.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.smartwallet.R;
import com.smartwallet.data.repository.AuthRepository;
import com.smartwallet.ui.MainActivity;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Authentication entry point. If a Firebase session already exists, we skip
 * straight to MainActivity. Otherwise we host the sign-in / sign-up / forgot
 * fragments in a simple back-stack.
 */
@AndroidEntryPoint
public class AuthActivity extends AppCompatActivity {

    @Inject AuthRepository authRepository;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Session resume: already signed in -> go to the app.
        if (authRepository.isSignedIn()) {
            goToApp();
            return;
        }

        setContentView(R.layout.activity_auth);
        if (savedInstanceState == null) {
            show(new SignInFragment(), false);
        }
    }

    /** Replace the current auth fragment. */
    public void show(Fragment fragment, boolean addToBackStack) {
        var tx = getSupportFragmentManager().beginTransaction()
                .replace(R.id.auth_container, fragment);
        if (addToBackStack) tx.addToBackStack(null);
        tx.commit();
    }

    public void onAuthenticated() {
        goToApp();
    }

    private void goToApp() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
