package hey.bread.vm.settings;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.file.FilePickerSettingsActivity;
import com.anbui.elephant.sound.EqualizerActivity;
import com.anbui.elephant.utils.ui.WindowUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.databinding.ActivitySettings2Binding;
import hey.bread.vm.utils.UIUtils;

import java.util.Objects;

public class Settings2Activity extends AppCompatActivity {

    ActivitySettings2Binding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivitySettings2Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(view -> finish());
        initialize();
    }

    private void initialize() {
        binding.lnNearbyDevices.setOnClickListener(v -> startActivity(new Intent(this, NearbyDevicesSettingsActivity.class)));

        binding.lnTheme.setOnClickListener(v -> startActivity(new Intent(this, ThemeActivity.class)));
        binding.lnNotification.setOnClickListener(v -> startActivity(new Intent(this, NotificationSettingsActivity.class)));
        binding.lnSearch.setOnClickListener(v -> startActivity(new Intent(this, SearchSettingsActivity.class)));
        binding.lnFilePicker.setOnClickListener(v -> startActivity(new Intent(this, FilePickerSettingsActivity.class)));
        binding.lnSystem.setOnClickListener(v -> startActivity(new Intent(this, SystemSettingsActivity.class)));

        binding.lnQemu.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainSettingsManager.class);
            intent.putExtra("goto", "qemu");
            startActivity(intent);
        });
        binding.lnImportExport.setOnClickListener(v -> startActivity(new Intent(this, ImportExportSettingsActivity.class)));

        binding.lnVnc.setOnClickListener(v -> startActivity(new Intent(this, VNCSettingsActivity.class)));
        binding.lnX11.setOnClickListener(v -> startActivity(new Intent(this, X11DisplaySettingsActivity.class)));

        binding.lnEqualizer.setOnClickListener(v -> startActivity(new Intent(this, EqualizerActivity.class)));
    }
}