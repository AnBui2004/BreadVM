package hey.bread.vm.creator;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.inputmethod.InputMethodManager;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;

import hey.bread.vm.R;
import hey.bread.vm.databinding.ActivityQemuParamsEditorBinding;
import hey.bread.vm.utils.UIUtils;

public class QemuParamsEditorActivity extends AppCompatActivity {

    ActivityQemuParamsEditorBinding binding;
    public static String result = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = ActivityQemuParamsEditorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));
        binding.appbar.post(() -> binding.appbar.setExpanded(false, false));
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        if (getIntent().hasExtra("content")) {
            result = getIntent().getStringExtra("content");
            binding.edittext1.setText(result);
        }

        binding.done.setOnClickListener(v -> {
            result = binding.edittext1.getText().toString();
            finish();
        });

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            binding.edittext1.requestFocus();
            binding.edittext1.setSelection(binding.edittext1.getText().length());
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.showSoftInput(binding.edittext1, InputMethodManager.SHOW_IMPLICIT);
        }, 200);
    }
}