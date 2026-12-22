package hey.bread.vm.settings;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.utils.ui.WindowUtils;

import java.util.Objects;

import hey.bread.vm.databinding.ActivityNearbyDevicesSettingsBinding;
import hey.bread.vm.utils.PermissionUtils;

public class NearbyDevicesSettingsActivity extends AppCompatActivity {

    ActivityNearbyDevicesSettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityNearbyDevicesSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(view -> finish());

        binding.lnEnabled.setOnClickListener(v -> PermissionUtils.requestAccessLocalNetworkPermission(this));
    }

    @Override
    public void onResume() {
        super.onResume();

        if (PermissionUtils.accessLocalNetworkPermission(this)) {
            binding.swEnabled.setChecked(true);
            binding.lnEnabled.setEnabled(false);
            binding.lnEnabled.setAlpha(0.5f);
        } else {
            binding.swEnabled.setChecked(false);
            binding.lnEnabled.setEnabled(true);
            binding.lnEnabled.setAlpha(1);
        }
    }
}