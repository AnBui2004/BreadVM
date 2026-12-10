package com.anbui.elephant.file;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.databinding.ElephantActivityFilePickerSettingsBinding;
import com.anbui.elephant.utils.ui.WindowUtils;

import java.util.Objects;

public class FilePickerSettingsActivity extends AppCompatActivity {

    ElephantActivityFilePickerSettingsBinding binding;
    FilePickerSettingsData settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ElephantActivityFilePickerSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(view -> finish());
        initialize();
    }

    private void initialize() {
        settings = new FilePickerSettingsData(this);

        binding.swEnabled.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.enable(isChecked);
            uiController(isChecked);
        });
        binding.lnEnabled.setOnClickListener(v -> binding.swEnabled.toggle());

        binding.swResume.setOnCheckedChangeListener((buttonView, isChecked) -> settings.resume(isChecked));
        binding.lnResume.setOnClickListener(v -> binding.swResume.toggle());

        binding.swDivider.setOnCheckedChangeListener((buttonView, isChecked) -> settings.divider(isChecked));
        binding.lnDivider.setOnClickListener(v -> binding.swDivider.toggle());

        binding.swShowHiddenFiles.setOnCheckedChangeListener((buttonView, isChecked) -> settings.showHiddenFiles(isChecked));
        binding.lnShowHiddenFiles.setOnClickListener(v -> binding.swShowHiddenFiles.toggle());

        binding.swResume.setChecked(settings.resume());
        binding.swDivider.setChecked(settings.divider());
        binding.swShowHiddenFiles.setChecked(settings.showHiddenFiles());
        binding.swEnabled.setChecked(settings.enable());

        uiController(binding.swEnabled.isChecked());
    }

    private void uiController(boolean isEnabled) {
        binding.lnAllOptions.setAlpha(isEnabled ? 1f : 0.5f);
        binding.lnResume.setEnabled(isEnabled);
        binding.lnDivider.setEnabled(isEnabled);
        binding.lnShowHiddenFiles.setEnabled(isEnabled);
    }
}
