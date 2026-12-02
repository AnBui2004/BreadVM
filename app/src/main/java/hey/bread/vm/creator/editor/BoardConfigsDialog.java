package hey.bread.vm.creator.editor;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;

import com.anbui.elephant.utils.DeviceUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.R;
import hey.bread.vm.creator.configs.ListManager;
import hey.bread.vm.creator.utils.EditorUtils;
import hey.bread.vm.creator.utils.VMCreatorSelector;
import hey.bread.vm.databinding.CreatorBoardDialogBinding;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.utils.DialogUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class BoardConfigsDialog extends BottomSheetDialogFragment {
    final String TAG = "BoardConfigsDialog";

    String vmId;
    DataItem configs;

    boolean isSave = true;

    long availableMemory = Integer.MAX_VALUE;
    long warningMemory = Integer.MAX_VALUE;

    public void setConfigs(DataItem configs) {
        this.configs = configs;
        if (configs != null) {
            vmId = configs.getId();
        }
    }

    CreatorBoardDialogBinding binding;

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

        availableMemory = DeviceUtils.getAvailableMemoryCapacity(requireActivity());
        warningMemory = availableMemory / 100 * 80;
        if (availableMemory - warningMemory >= 1024) warningMemory = availableMemory / 100 * 90;
        if (availableMemory - warningMemory >= 1024) warningMemory = availableMemory / 100 * 95;

        binding = CreatorBoardDialogBinding.inflate(getLayoutInflater());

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

    BoardConfigsDialogCallback callback;

    public void setOnDismiss(BoardConfigsDialogCallback callback) {
        this.callback = callback;
    }

    public interface BoardConfigsDialogCallback {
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

        binding.sbvMachine.setOnClickListener(v -> VMCreatorSelector.machine(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getMachine(), ((position, name, value) -> {
            configs.setMachine(position);
            binding.sbvMachine.setItemName(name);
        })));

        if (!MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.X86_64_ARCH) &&
                !MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.I386_ARCH)) {
            binding.sbvMachine.setBackgroundResource(R.drawable.object_shape_single_high);
            binding.cbvHpet.setVisibility(View.GONE);
        }

        binding.sbvCpu.setOnClickListener(v -> VMCreatorSelector.cpu(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getCpu(), ((position, name, value) -> {
            configs.setCpu(position);
            binding.sbvCpu.setItemName(name);
        })));

        binding.sbvCore.setOnClickListener(v -> VMCreatorSelector.cpuCore(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getCores(), ((position, name, value) -> {
            configs.setCores(position);
            binding.sbvCore.setItemName(name);
        })));

        binding.sbvThread.setOnClickListener(v -> VMCreatorSelector.cpuThread(requireActivity(), MainSettingsManager.getArch(requireContext()), configs.getThreads(), ((position, name, value) -> {
            configs.setThreads(position);
            binding.sbvThread.setItemName(name);
        })));

        if (MainSettingsManager.getArch(requireContext()).equals(MainSettingsManager.PPC_ARCH)) {
            binding.cbvNestedVirtualization.setVisibility(View.GONE);
            binding.sbvThread.setBackground(AppCompatResources.getDrawable(requireContext(), R.drawable.object_shape_bottom_high));
        }


        binding.cpiMemory.setEndIconOnClickListener(v -> {
            // 11 = 1024
            int postion = 11;
            boolean markSelected = false;

            if (binding.tietMemory.getText() != null && !binding.tietMemory.getText().toString().isEmpty()) {
                int current = Integer.parseInt(binding.tietMemory.getText().toString());
                int nearest = Integer.MAX_VALUE;
                ArrayList<HashMap<String, Object>> list = ListManager.memoryCapacity(requireContext(), MainSettingsManager.getArch(requireContext()), false);

                for (int i = 0; i < list.size(); i++) {
                    int distance = Math.abs(((int) list.get(i).get("value")) - current);
                    if (distance == 0) {
                        postion = i;
                        markSelected = true;
                        break;
                    } else if (distance < nearest) {
                        nearest = distance;
                        postion = i;
                    }
                }
            }


            VMCreatorSelector.memory(requireActivity(), MainSettingsManager.getArch(requireContext()), false, postion, markSelected, ((position, name, value) -> {
                binding.tietMemory.setText(value.toString());
                binding.tietMemory.setSelection(value.toString().length());
            }));
        });

        binding.tietMemory.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable editable) {
                if (!editable.toString().isEmpty() && Integer.parseInt(editable.toString()) >= warningMemory) {
                    binding.cpiMemory.setError(getString(R.string.capacity_too_large));
                } else {
                    binding.cpiMemory.setError(null);
                }
            }
        });

        load();
    }

    private void load() {
        if (!isAdded()) return;

        binding.sbvMachine.setItemName(Objects.requireNonNull(VMCreatorSelector.getMachine(requireContext(), MainSettingsManager.getArch(requireContext()), configs.getMachine()).get("name")).toString());
        binding.cbvHpet.setChecked(configs.isHpet());

        binding.sbvCpu.setItemName(Objects.requireNonNull(VMCreatorSelector.getCpu(requireContext(), MainSettingsManager.getArch(requireContext()), configs.getCpu()).get("name")).toString());
        binding.sbvCore.setItemName(Objects.requireNonNull(VMCreatorSelector.getCpuCore(MainSettingsManager.getArch(requireContext()), configs.getCores()).get("value")).toString());
        binding.sbvThread.setItemName(String.valueOf(configs.getThreads() + 1));
        binding.cbvNestedVirtualization.setChecked(configs.isNvirt());

        binding.tietMemory.setText(String.valueOf(configs.getMemory()));

        binding.cbvBattery.setChecked(configs.isBattery());
    }

    private void save() {
        configs.setHpet(binding.cbvHpet.isChecked());
        configs.setNvirt(binding.cbvNestedVirtualization.isChecked());
        configs.setMemory(binding.tietMemory.getText() == null || binding.tietMemory.getText().toString().isEmpty() ? 0 : Integer.parseInt(binding.tietMemory.getText().toString()));
        configs.setBattery(binding.cbvBattery.isChecked());
    }
}
