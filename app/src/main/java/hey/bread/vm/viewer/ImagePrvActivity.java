package hey.bread.vm.viewer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.anbui.elephant.utils.ColorUtils;
import com.anbui.elephant.utils.ui.ThemeUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.bumptech.glide.Glide;
import com.google.android.material.color.MaterialColors;

import hey.bread.vm.R;
import hey.bread.vm.databinding.IvPrvBinding;
import hey.bread.vm.utils.UIUtils;

public class ImagePrvActivity extends AppCompatActivity {
    IvPrvBinding binding;
    boolean isInvertedBackground;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowUtils.edgeToEdge(this);
        binding = IvPrvBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));
        if (getIntent().hasExtra("uri")) {
            Glide.with(this).load(getIntent().getStringExtra("uri")).placeholder(R.drawable.progress_activity_24px).error(R.drawable.broken_image_24px).into(binding.ivPrv);
        }

        binding.btnChangeBackground.setOnClickListener(v -> {
            int newBackgroundColor = MaterialColors.getColor(binding.main, isInvertedBackground ? com.google.android.material.R.attr.colorSurface : com.google.android.material.R.attr.colorOnSurface);
            binding.main.setBackgroundColor(newBackgroundColor);
            ThemeUtils.setLightStatusBar(ImagePrvActivity.this, ColorUtils.isLight(newBackgroundColor));
            isInvertedBackground = !isInvertedBackground;
        });
    }
}
