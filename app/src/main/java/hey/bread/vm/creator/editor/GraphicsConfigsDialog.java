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
import hey.bread.vm.databinding.CreatorGraphicsDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.utils.DialogUtils;

import java.util.Objects;

public class GraphicsConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "GraphicsConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorGraphicsDialogBinding binding;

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

        binding = CreatorGraphicsDialogBinding.inflate(getLayoutInflater());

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

    GraphicsConfigsDialogCallback callback;

    public void setOnDismiss(GraphicsConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface GraphicsConfigsDialogCallback {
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

        binding.sbvCardType.setOnClickListener(v -> VMCreatorSelector.graphicsCard(requireActivity(), configs.getGraphicCard(), ((position, name, value) -> {
            configs.setGraphicCard(position);
            binding.sbvCardType.setItemName(name);
        })));

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvCardType.setItemName(Objects.requireNonNull(VMCreatorSelector.getGraphicsCard(requireActivity(), configs.getGraphicCard()).get("name")).toString());
    }

    private void save() {

    }
}
