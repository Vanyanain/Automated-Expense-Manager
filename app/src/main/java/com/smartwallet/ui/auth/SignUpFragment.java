package com.smartwallet.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.smartwallet.R;
import com.smartwallet.data.repository.AuthRepository;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SignUpFragment extends Fragment {

    @Inject AuthRepository authRepository;

    private TextInputLayout layoutEmail, layoutPassword, layoutConfirm;
    private TextInputEditText inputEmail, inputPassword, inputConfirm;
    private MaterialButton buttonSignUp;
    private ProgressBar progress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sign_up, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        MaterialToolbar toolbar = v.findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(x -> requireActivity().getOnBackPressedDispatcher().onBackPressed());

        layoutEmail = v.findViewById(R.id.layout_email);
        layoutPassword = v.findViewById(R.id.layout_password);
        layoutConfirm = v.findViewById(R.id.layout_confirm);
        inputEmail = v.findViewById(R.id.input_email);
        inputPassword = v.findViewById(R.id.input_password);
        inputConfirm = v.findViewById(R.id.input_confirm);
        buttonSignUp = v.findViewById(R.id.button_sign_up);
        progress = v.findViewById(R.id.progress);

        buttonSignUp.setOnClickListener(x -> attemptSignUp());
    }

    private void attemptSignUp() {
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        layoutConfirm.setError(null);

        String email = text(inputEmail);
        String password = text(inputPassword);
        String confirm = text(inputConfirm);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.auth_invalid_email));
            return;
        }
        if (password.length() < 6) {
            layoutPassword.setError(getString(R.string.auth_password_too_short));
            return;
        }
        if (!password.equals(confirm)) {
            layoutConfirm.setError(getString(R.string.auth_passwords_mismatch));
            return;
        }

        showLoading(true);
        authRepository.signUpWithEmail(email, password, result -> {
            showLoading(false);
            if (result.success) ((AuthActivity) requireActivity()).onAuthenticated();
            else toast(result.error);
        });
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonSignUp.setEnabled(!loading);
    }

    private static String text(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
    private void toast(String m) {
        if (m != null) android.widget.Toast.makeText(requireContext(), m,
                android.widget.Toast.LENGTH_LONG).show();
    }
}
