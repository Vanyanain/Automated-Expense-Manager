package com.smartwallet.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartwallet.R;
import com.smartwallet.data.repository.AuthRepository;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SignInFragment extends Fragment {

    @Inject AuthRepository authRepository;

    private TextInputLayout layoutEmail, layoutPassword;
    private TextInputEditText inputEmail, inputPassword;
    private MaterialButton buttonSignIn, buttonGoogle;
    private ProgressBar progress;

    private GoogleSignInClient googleClient;
    private ActivityResultLauncher<Intent> googleLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // default_web_client_id is generated from google-services.json at build time.
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(
                GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleClient = GoogleSignIn.getClient(requireContext(), gso);

        googleLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    try {
                        GoogleSignInAccount account = GoogleSignIn
                                .getSignedInAccountFromIntent(result.getData())
                                .getResult(ApiException.class);
                        if (account != null && account.getIdToken() != null) {
                            firebaseGoogleAuth(account.getIdToken());
                        } else {
                            showLoading(false);
                        }
                    } catch (ApiException e) {
                        showLoading(false);
                        toast("Google sign-in failed");
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sign_in, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        layoutEmail = v.findViewById(R.id.layout_email);
        layoutPassword = v.findViewById(R.id.layout_password);
        inputEmail = v.findViewById(R.id.input_email);
        inputPassword = v.findViewById(R.id.input_password);
        buttonSignIn = v.findViewById(R.id.button_sign_in);
        buttonGoogle = v.findViewById(R.id.button_google);
        progress = v.findViewById(R.id.progress);

        buttonSignIn.setOnClickListener(x -> attemptSignIn());
        buttonGoogle.setOnClickListener(x -> {
            showLoading(true);
            googleLauncher.launch(googleClient.getSignInIntent());
        });
        v.findViewById(R.id.link_sign_up).setOnClickListener(x ->
                host().show(new SignUpFragment(), true));
        v.findViewById(R.id.link_forgot).setOnClickListener(x ->
                host().show(new ForgotPasswordFragment(), true));
    }

    private void attemptSignIn() {
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        String email = text(inputEmail);
        String password = text(inputPassword);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.auth_invalid_email));
            return;
        }
        if (password.length() < 6) {
            layoutPassword.setError(getString(R.string.auth_password_too_short));
            return;
        }

        showLoading(true);
        authRepository.signInWithEmail(email, password, result -> {
            showLoading(false);
            if (result.success) host().onAuthenticated();
            else toast(result.error);
        });
    }

    private void firebaseGoogleAuth(String idToken) {
        authRepository.signInWithGoogleIdToken(idToken, result -> {
            showLoading(false);
            if (result.success) host().onAuthenticated();
            else toast(result.error);
        });
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonSignIn.setEnabled(!loading);
        buttonGoogle.setEnabled(!loading);
    }

    private AuthActivity host() { return (AuthActivity) requireActivity(); }
    private static String text(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
    private void toast(String m) {
        if (m != null) android.widget.Toast.makeText(requireContext(), m,
                android.widget.Toast.LENGTH_LONG).show();
    }
}
