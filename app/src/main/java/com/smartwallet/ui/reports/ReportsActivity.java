package com.smartwallet.ui.reports;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.smartwallet.R;

import java.io.File;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ReportsActivity extends AppCompatActivity {

    private ReportsViewModel vm;
    private MaterialSwitch taxSwitch;
    private View progress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);
        vm = new ViewModelProvider(this).get(ReportsViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        taxSwitch = findViewById(R.id.switch_tax);
        progress = findViewById(R.id.progress);

        findViewById(R.id.button_csv).setOnClickListener(v -> run(ReportsViewModel.Format.CSV));
        findViewById(R.id.button_excel).setOnClickListener(v -> run(ReportsViewModel.Format.EXCEL));
        findViewById(R.id.button_pdf).setOnClickListener(v -> run(ReportsViewModel.Format.PDF));

        vm.getExportedFile().observe(this, file -> {
            progress.setVisibility(View.GONE);
            if (file != null) shareFile(file);
        });
        vm.getError().observe(this, msg -> {
            progress.setVisibility(View.GONE);
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        });
    }

    private void run(ReportsViewModel.Format format) {
        progress.setVisibility(View.VISIBLE);
        vm.export(format, taxSwitch.isChecked());
    }

    private void shareFile(File file) {
        Uri uri = FileProvider.getUriForFile(this,
                getPackageName() + ".fileprovider", file);
        String mime = file.getName().endsWith(".pdf") ? "application/pdf"
                : file.getName().endsWith(".xlsx")
                    ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    : "text/csv";
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(mime);
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, getString(R.string.export_share)));
        Toast.makeText(this, getString(R.string.export_done, file.getName()), Toast.LENGTH_SHORT).show();
    }
}
