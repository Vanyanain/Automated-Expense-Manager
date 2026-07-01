package com.smartwallet.ui.dashboard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.smartwallet.R;
import com.smartwallet.ml.VoiceCommandParser;
import com.smartwallet.ui.expenses.ExpenseDetailActivity;

import java.util.ArrayList;

/**
 * Hands-free expense entry. Wraps {@link SpeechRecognizer}; the recognized text
 * is parsed by {@link VoiceCommandParser} and pre-fills {@link ExpenseDetailActivity}.
 */
public class VoiceAddActivity extends AppCompatActivity {

    private static final int REQ_MIC = 101;

    private SpeechRecognizer recognizer;
    private TextView statusText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_add);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        statusText = findViewById(R.id.status_text);
        MaterialButton listen = findViewById(R.id.button_listen);

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText(R.string.voice_not_available);
            listen.setEnabled(false);
            return;
        }
        listen.setOnClickListener(v -> ensurePermissionThenListen());
    }

    private void ensurePermissionThenListen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        } else {
            startListening();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_MIC) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                statusText.setText(R.string.voice_permission_needed);
            }
        }
    }

    private void startListening() {
        statusText.setText(R.string.voice_listening);
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int error) {
                statusText.setText(R.string.voice_prompt);
            }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches =
                        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) handleUtterance(matches.get(0));
                else statusText.setText(R.string.voice_prompt);
            }
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        recognizer.startListening(intent);
    }

    private void handleUtterance(String utterance) {
        VoiceCommandParser.Result result = VoiceCommandParser.parse(utterance);
        Intent i = new Intent(this, ExpenseDetailActivity.class);
        if (result != null) {
            i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_AMOUNT_MINOR, result.amountMinor);
            if (result.merchant != null) {
                i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_MERCHANT, result.merchant);
            }
            i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_CURRENCY, "INR");
        }
        startActivity(i);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }
}
