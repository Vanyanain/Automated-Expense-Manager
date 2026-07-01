package com.smartwallet.widgets;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.smartwallet.ui.scan.ScanActivity;

/**
 * Transparent trampoline launched from the home-screen widget. Immediately
 * starts the scan flow and finishes, so tapping the widget feels instant.
 */
public class WidgetAddActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent scan = new Intent(this, ScanActivity.class);
        scan.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(scan);
        finish();
    }
}
