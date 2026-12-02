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
import hey.bread.vm.databinding.CreatorNetworkDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.utils.DialogUtils;

import java.util.Objects;

public class NetworkConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "NetworkConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorNetworkDialogBinding binding;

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

        binding = CreatorNetworkDialogBinding.inflate(getLayoutInflater());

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

    NetworkConfigsDialogCallback callback;

    public void setOnDismiss(NetworkConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface NetworkConfigsDialogCallback {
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

        binding.sbvCardType.setOnClickListener(v -> VMCreatorSelector.networkCard(requireActivity(), configs.getNetworkCard(), ((position, name, value) -> {
            configs.setNetworkCard(position);
            binding.sbvCardType.setItemName(name);
        })));

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvCardType.setItemName(Objects.requireNonNull(VMCreatorSelector.getNetworkCard(requireActivity(), configs.getNetworkCard()).get("name")).toString());

        if (MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.PPC_ARCH)) {
            binding.cbvWifiCardDummy.setVisibility(View.GONE);
            binding.sbvCardType.setBackground(AppCompatResources.getDrawable(requireContext(), R.drawable.object_shape_single_high));
        } else {
            binding.cbvWifiCardDummy.setChecked(configs.isWifi());
        }
    }

    private void save() {
        configs.setWifi(binding.cbvWifiCardDummy.isChecked());
    }
}
