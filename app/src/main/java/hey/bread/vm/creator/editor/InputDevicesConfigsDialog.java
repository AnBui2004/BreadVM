package hey.bread.vm.creator.editor;

import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.creator.utils.EditorUtils;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.CreatorInputDevicesDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.param.ParamManager;
import hey.bread.vm.utils.DialogUtils;

import java.util.Objects;

public class InputDevicesConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "InputDevicesConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorInputDevicesDialogBinding binding;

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

        binding = CreatorInputDevicesDialogBinding.inflate(getLayoutInflater());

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

    InputDevicesConfigsDialogCallback callback;

    public void setOnDismiss(InputDevicesConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface InputDevicesConfigsDialogCallback {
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

        binding.sbvUsbController.setOnClickListener(v -> VMCreatorSelector.usbController(requireActivity(), configs.getUsbController(), ((position, name, value) -> {
            if (position == 0 && ParamManager.isUsbControllerRequired(configs)) {
                DialogUtils.oopsDialog(requireActivity(), getString(R.string.usb_controller_required_content));
                return;
            }

            configs.setUsbController(position);
            binding.sbvUsbController.setItemName(name);
        })));

        binding.sbvMouse.setOnClickListener(v -> VMCreatorSelector.mouse(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getMouse(), ((position, name, value) -> {
            configs.setMouse(position);
            binding.sbvMouse.setItemName(name);

            checkUsbController();
        })));

        binding.sbvKeyboard.setOnClickListener(v -> VMCreatorSelector.keyboard(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getKeyboard(), ((position, name, value) -> {
            configs.setKeyboard(position);
            binding.sbvKeyboard.setItemName(name);

            checkUsbController();
        })));

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvUsbController.setItemName(Objects.requireNonNull(VMCreatorSelector.getUsbController(requireActivity(), configs.getUsbController()).get("name")).toString());
        binding.sbvMouse.setItemName(Objects.requireNonNull(VMCreatorSelector.getMouse(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getMouse()).get("name")).toString());
        binding.sbvKeyboard.setItemName(Objects.requireNonNull(VMCreatorSelector.getKeyboard(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getKeyboard()).get("name")).toString());
    }

    private void save() {

    }

    void checkUsbController() {
        if (configs.getUsbController() == 0 && ParamManager.isUsbControllerRequired(configs)) {
            configs.setUsbController(1);
            binding.sbvUsbController.setItemName(Objects.requireNonNull(VMCreatorSelector.getUsbController(requireActivity(), configs.getUsbController()).get("name")).toString());
        }
    }
}
