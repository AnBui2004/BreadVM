package hey.bread.vm.settings;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.utils.ui.WindowUtils;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

import java.util.Objects;

import hey.bread.vm.databinding.ActivityDiagnosticsAndActivitySettingsBinding;
import hey.bread.vm.utils.UIUtils;

public class DiagnosticsAndActivitySettingsActivity extends AppCompatActivity {

    ActivityDiagnosticsAndActivitySettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityDiagnosticsAndActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        binding.toolbar.setNavigationOnClickListener(view -> finish());
        initialize();
    }

    private void initialize() {
        binding.swSendActivityData.setOnCheckedChangeListener((buttonView, isChecked) -> {
            SettingsData.sendActivityData(this, isChecked);
            FirebaseAnalytics.getInstance(getApplicationContext()).setAnalyticsCollectionEnabled(isChecked);
        });
        binding.lnSendActivityData.setOnClickListener(v -> binding.swSendActivityData.toggle());

        binding.swSendDiagnosticData.setOnCheckedChangeListener((buttonView, isChecked) -> {
            SettingsData.sendDiagnosticData(this, isChecked);
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(isChecked);
        });
        binding.lnSendDiagnosticData.setOnClickListener(v -> binding.swSendDiagnosticData.toggle());

        binding.swSendActivityData.setChecked(SettingsData.sendActivityData(this));
        binding.swSendDiagnosticData.setChecked(SettingsData.sendActivityData(this));
    }
}