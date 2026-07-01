package com.smartwallet.ui.scan;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.common.util.concurrent.ListenableFuture;
import com.smartwallet.R;
import com.smartwallet.ml.ParsedReceipt;
import com.smartwallet.ml.ReceiptScanner;
import com.smartwallet.ui.expenses.ExpenseDetailActivity;
import com.smartwallet.util.ImageUtil;

import java.util.concurrent.ExecutionException;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Receipt scanner. Shows a CameraX preview, captures a frame (or lets the user
 * pick from the gallery), runs the {@link ReceiptScanner}, and routes the
 * parsed result into {@link ExpenseDetailActivity} for review.
 */
@AndroidEntryPoint
public class ScanActivity extends AppCompatActivity {

    @Inject ReceiptScanner scanner;

    private PreviewView previewView;
    private View processingOverlay;
    private ImageCapture imageCapture;

    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        previewView = findViewById(R.id.preview_view);
        processingOverlay = findViewById(R.id.processing_overlay);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        FloatingActionButton capture = findViewById(R.id.button_capture);
        capture.setOnClickListener(v -> takePhoto());

        MaterialButton gallery = findViewById(R.id.button_gallery);
        gallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        registerLaunchers();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void registerLaunchers() {
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) startCamera();
                    else {
                        Toast.makeText(this, R.string.permission_camera_rationale,
                                Toast.LENGTH_LONG).show();
                    }
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(), uri -> {
                    if (uri != null) scanFromUri(uri);
                });
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                        preview, imageCapture);
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, R.string.scan_failed, Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) return;
        showProcessing(true);
        imageCapture.takePicture(ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageCapturedCallback() {
                    @Override
                    public void onCaptureSuccess(@NonNull ImageProxy image) {
                        int rotation = image.getImageInfo().getRotationDegrees();
                        Bitmap bmp = ImageUtil.toBitmap(image);
                        image.close();
                        if (bmp == null) { fail(); return; }
                        runScanner(bmp, rotation);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        fail();
                    }
                });
    }

    private void scanFromUri(Uri uri) {
        showProcessing(true);
        scanner.scan(this, uri, new ReceiptScanner.Callback() {
            @Override public void onSuccess(@NonNull ParsedReceipt receipt) { route(receipt); }
            @Override public void onError(@NonNull Throwable error) { fail(); }
        });
    }

    private void runScanner(Bitmap bmp, int rotation) {
        scanner.scan(bmp, rotation, ReceiptScanner.Script.LATIN, new ReceiptScanner.Callback() {
            @Override public void onSuccess(@NonNull ParsedReceipt receipt) { route(receipt); }
            @Override public void onError(@NonNull Throwable error) { fail(); }
        });
    }

    private void route(ParsedReceipt receipt) {
        // ReceiptScanner delivers callbacks on a background executor; touch views on the UI thread.
        runOnUiThread(() -> {
            showProcessing(false);
            Intent i = new Intent(this, ExpenseDetailActivity.class);
            if (receipt.merchantName != null)
                i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_MERCHANT, receipt.merchantName);
            if (receipt.totalAmountMinor != null)
                i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_AMOUNT_MINOR, receipt.totalAmountMinor);
            if (receipt.currency != null)
                i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_CURRENCY, receipt.currency);
            if (receipt.date != null)
                i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_DATE, receipt.date);
            i.putExtra(ExpenseDetailActivity.EXTRA_PARSED_CONFIDENCE, receipt.overallConfidence());
            startActivity(i);
            finish();
        });
    }

    private void fail() {
        // Callback arrives off the main thread; showProcessing and Toast must run on it.
        runOnUiThread(() -> {
            showProcessing(false);
            Toast.makeText(this, R.string.scan_failed, Toast.LENGTH_LONG).show();
        });
    }

    private void showProcessing(boolean show) {
        processingOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        scanner.close();
    }
}
