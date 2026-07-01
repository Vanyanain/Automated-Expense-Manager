package com.smartwallet.ml;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Wraps Google ML Kit's on-device Text Recognition and post-processes the
 * raw output through {@link ReceiptParser}.
 *
 * <p>Two recognizers are held: Latin and Devanagari. The Latin one handles
 * English / Spanish / French / German / Italian; Devanagari handles Hindi and
 * other Indic scripts. The caller can pick a script — the default flow runs
 * Latin first and falls back to Devanagari only if the Latin pass returns
 * mostly empty text (script detection happens at the call site).
 *
 * <p>All callbacks dispatch on the main thread by default. Pass a custom
 * executor if you'd rather handle them off the main thread.
 */
public class ReceiptScanner {

    public enum Script { LATIN, DEVANAGARI }

    private final TextRecognizer latinRecognizer;
    private final TextRecognizer devanagariRecognizer;
    private final ReceiptParser parser;
    private final Executor callbackExecutor;

    public ReceiptScanner(@NonNull ReceiptParser parser) {
        this(parser, Executors.newSingleThreadExecutor());
    }

    public ReceiptScanner(@NonNull ReceiptParser parser, @NonNull Executor callbackExecutor) {
        this.parser = parser;
        this.callbackExecutor = callbackExecutor;
        this.latinRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        this.devanagariRecognizer = TextRecognition.getClient(
                new DevanagariTextRecognizerOptions.Builder().build());
    }

    public interface Callback {
        @MainThread void onSuccess(@NonNull ParsedReceipt receipt);
        @MainThread void onError(@NonNull Throwable error);
    }

    // ---------------------------------------------------------------
    // Bitmap entry point — easiest for CameraX ImageCapture.
    // ---------------------------------------------------------------
    public void scan(@NonNull Bitmap bitmap, @NonNull Callback cb) {
        scan(bitmap, /*rotationDegrees*/ 0, Script.LATIN, cb);
    }

    public void scan(@NonNull Bitmap bitmap, int rotationDegrees,
                     @NonNull Script script, @NonNull Callback cb) {
        InputImage image = InputImage.fromBitmap(bitmap, rotationDegrees);
        runRecognition(image, script, cb, /*allowFallback*/ true);
    }

    // ---------------------------------------------------------------
    // URI entry point — for gallery picks.
    // ---------------------------------------------------------------
    public void scan(@NonNull Context ctx, @NonNull Uri uri, @NonNull Callback cb) {
        try {
            InputImage image = InputImage.fromFilePath(ctx, uri);
            runRecognition(image, Script.LATIN, cb, /*allowFallback*/ true);
        } catch (IOException ioe) {
            callbackExecutor.execute(() -> cb.onError(ioe));
        }
    }

    // ---------------------------------------------------------------
    // Internal: do the recognition, parse, and dispatch.
    // ---------------------------------------------------------------
    private void runRecognition(@NonNull InputImage image, @NonNull Script script,
                                @NonNull Callback cb, boolean allowFallback) {
        TextRecognizer recognizer =
                script == Script.DEVANAGARI ? devanagariRecognizer : latinRecognizer;

        Task<Text> task = recognizer.process(image);
        task.addOnSuccessListener(callbackExecutor, text -> {
            String raw = text.getText();
            // If Latin pass returned very little text, try Devanagari as a fallback.
            if (allowFallback && script == Script.LATIN && letterCount(raw) < 6) {
                runRecognition(image, Script.DEVANAGARI, cb, /*allowFallback*/ false);
                return;
            }
            ParsedReceipt parsed = parser.parse(raw);
            cb.onSuccess(parsed);
        });
        task.addOnFailureListener(callbackExecutor, cb::onError);
    }

    /** Quick heuristic to decide whether the Latin pass got anything useful. */
    private static int letterCount(@Nullable String s) {
        if (s == null) return 0;
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetter(s.charAt(i))) n++;
        }
        return n;
    }

    /** Releases the underlying ML Kit resources. Safe to call multiple times. */
    public void close() {
        try { latinRecognizer.close(); } catch (Exception ignored) {}
        try { devanagariRecognizer.close(); } catch (Exception ignored) {}
    }
}
