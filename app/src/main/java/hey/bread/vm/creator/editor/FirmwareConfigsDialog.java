package hey.bread.vm.creator.editor;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.creator.utils.EditorUtils;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.CreatorFirmwareDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.utils.DialogUtils;

import java.util.Objects;

public class FirmwareConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "FirmwareConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorFirmwareDialogBinding binding;

    @NonNull
    @Override
    public BottomSheetDialog onCreateDialog(Bundle savedInstanceState) {
        // This can happen after the app is freed from memory and then reopened.
        if (configs == null) {
            isSave = false;
            if (savedInstanceState == null) DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong));
            dismiss();
            return EditorUtils.getDummyDialog(requireActivity());
        }

        binding = CreatorFirmwareDialogBinding.inflate(getLayoutInflater());

        BottomSheetDialog dialog = new BottomSheetDialog(requireActivity());
        dialog.setContentView(binding.getRoot());

        initialize();

        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });

        return dialog;
    }

    FirmwareConfigsDialogCallback callback;

    public void setOnDismiss(FirmwareConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface FirmwareConfigsDialogCallback {
        void onDismiss(DataItem configs);
    }

    public void onDismiss(@NonNull DialogInterface dialogInterface) {
        super.onDismiss(dialogInterface);
        if (callback != null && isSave) {
            save();
            callback.onDismiss(configs);
        }
    }

    // Auto save.
    public void onPause() {
        super.onPause();
        if (callback != null && isSave) {
            save();
            callback.onDismiss(configs);
        }
    }

    private void initialize() {
        if (!isAdded()) return;

        binding.sbvBootfrom.setOnClickListener(v -> VMCreatorSelector.bootFrom(requireActivity(), configs.getBootFrom(), ((position, name, value) -> {
            configs.setBootFrom(position);
            binding.sbvBootfrom.setItemName(name);
        })));

        binding.cbvShowbootmenu.setOnCheckedChangeListener((v, isChecked) -> configs.setShowBootMenu(isChecked));

        binding.cbvUselocaltime.setOnCheckedChangeListener((v, isChecked) -> configs.setUseLocalTime(isChecked));

        if (!MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.X86_64_ARCH) && !MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.I386_ARCH)) {
            binding.cbvUseuefi.setVisibility(View.GONE);
            binding.cbvUseDefaultBios.setBackground(AppCompatResources.getDrawable(requireContext(), R.drawable.object_shape_single_high));
        } else {
            binding.cbvUseuefi.setOnCheckedChangeListener((v, isChecked) -> configs.setUseUefi(isChecked));
        }

        binding.cbvUseDefaultBios.setOnCheckedChangeListener((v, isChecked) -> {
            configs.setUseDefaultBios(isChecked);
            binding.cbvUseuefi.setEnabled(isChecked);
        });

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvBootfrom.setItemName(Objects.requireNonNull(VMCreatorSelector.getBootFrom(requireActivity(), configs.getBootFrom()).get("name")).toString());

        binding.cbvShowbootmenu.setChecked(configs.isShowBootMenu());

        if (MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.X86_64_ARCH)) {
            binding.cbvUseuefi.setChecked(configs.isUseUefi());
        } else {
            binding.cbvUseuefi.setVisibility(View.GONE);
        }

        binding.cbvUseDefaultBios.setChecked(configs.isUseDefaultBios());

        binding.cbvUseuefi.setEnabled(configs.isUseDefaultBios());

        binding.cbvUselocaltime.setChecked(configs.isUseLocalTime());
    }

    private void save() {
        configs.setShowBootMenu(binding.cbvShowbootmenu.isChecked());

        configs.setUseUefi(binding.cbvUseuefi.isChecked());
        configs.setUseDefaultBios(binding.cbvUseDefaultBios.isChecked());
        configs.setUseLocalTime(binding.cbvUselocaltime.isChecked());
    }
}
