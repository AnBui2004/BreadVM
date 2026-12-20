package hey.bread.vm.creator.editor;

import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import hey.bread.vm.R;
import hey.bread.vm.creator.utils.EditorUtils;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.CreatorSoundDialogBinding;
import com.anbui.elephant.database.bread.DataItem;

import hey.bread.vm.manager.param.ParamManager;
import hey.bread.vm.utils.DialogUtils;

import java.util.Objects;

public class SoundConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "SoundConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorSoundDialogBinding binding;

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

        binding = CreatorSoundDialogBinding.inflate(getLayoutInflater());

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

    SoundConfigsDialogCallback callback;

    public void setOnDismiss(SoundConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface SoundConfigsDialogCallback {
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

        binding.sbvCardType.setOnClickListener(v -> VMCreatorSelector.soundCard(requireActivity(), configs.getSoundCard(), ((position, name, value) -> {
            configs.setSoundCard(position);
            binding.sbvCardType.setItemName(name);
        })));

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvCardType.setItemName(Objects.requireNonNull(VMCreatorSelector.getSoundCard(requireActivity(), configs.getSoundCard()).get("name")).toString());
    }

    private void save() {
        checkUsbController();
    }

    void checkUsbController() {
        if (configs.getUsbController() < 3 && ParamManager.isUsbControllerRequired(configs)) {
            configs.setUsbController(3);
        }
    }
}
