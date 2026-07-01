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
public class ForgotPasswordFragment extends Fragment {

    @Inject AuthRepository authRepository;

    private TextInputLayout layoutEmail;
    private TextInputEditText inputEmail;
    private MaterialButton buttonReset;
    private ProgressBar progress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_forgot_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        MaterialToolbar toolbar = v.findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(x ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        layoutEmail = v.findViewById(R.id.layout_email);
        inputEmail = v.findViewById(R.id.input_email);
        buttonReset = v.findViewById(R.id.button_reset);
        progress = v.findViewById(R.id.progress);

        buttonReset.setOnClickListener(x -> attemptReset());
    }

    private void attemptReset() {
        layoutEmail.setError(null);
        String email = text(inputEmail);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.auth_invalid_email));
            return;
        }
        showLoading(true);
        authRepository.sendPasswordReset(email, result -> {
            showLoading(false);
            if (result.success) {
                toast(getString(R.string.auth_reset_sent));
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
            } else {
                toast(result.error);
            }
        });
    }

    private void showLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonReset.setEnabled(!loading);
    }

    private static String text(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
    private void toast(String m) {
        if (m != null) android.widget.Toast.makeText(requireContext(), m,
                android.widget.Toast.LENGTH_LONG).show();
    }
}
