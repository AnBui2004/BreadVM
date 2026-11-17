package hey.bread.vm.settings;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.utils.ui.WindowUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.databinding.ActivitySearchSettingsBinding;
import hey.bread.vm.utils.UIUtils;

import java.util.Objects;

public class SearchSettingsActivity extends AppCompatActivity {

    ActivitySearchSettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivitySearchSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(view -> finish());
        initialize();
    }

    private void initialize() {
        binding.swRandomSuggestion.setOnCheckedChangeListener((buttonView, isChecked) -> MainSettingsManager.setSearchRandomSuggestion(this, isChecked));
        binding.lnRandomSuggestion.setOnClickListener(v -> binding.swRandomSuggestion.toggle());

        binding.swFilters.setOnCheckedChangeListener((buttonView, isChecked) -> MainSettingsManager.setSearchFilters(this, isChecked));
        binding.lnFilters.setOnClickListener(v -> binding.swFilters.toggle());

        binding.swRandomSuggestion.setChecked(MainSettingsManager.getSearchRandomSuggestion(this));
        binding.swFilters.setChecked(MainSettingsManager.getSearchFilters(this));
    }
}