package hey.bread.vm.creator;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.InputMethodManager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ImageUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;

import java.io.File;
import java.util.Objects;

import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogNewBranchBinding;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.RomOptionsDialog;
import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.database.DatabaseTree;
import hey.bread.vm.utils.DialogUtils;

public class BranchCreator extends DialogFragment {
    DialogNewBranchBinding binding;
    boolean isEdit;
    DataItem config;

    public BranchCreator(DataItem config) {
        this.config = config;
        if (config != null) isEdit = true;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogNewBranchBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        if (config != null) {
            binding.tvTitle.setText(R.string.edit);
            binding.btnCreate.setText(R.string.save);
            binding.edNewName.setText(config.getName());
            binding.edNewName.setSelection(config.getName().length());
        }

        binding.btnCreate.setOnClickListener(v -> {
            save();

            if (isPickedNewThumbnail)
                if (!config.getThumbnail().isEmpty() && !DatabaseTree.saveThumbnail(config.getId())) {
                    DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong_please_try_again_later));
                    isEdit = true;
                    return;
                } else if (config.getThumbnail().isEmpty()) {
                    IOFileUtils.delete(DatabaseTree.getTempThumbnailPath(config.getId()));
                    IOFileUtils.delete(DatabaseTree.getThumbnailPath(config.getId()));
                }

            if (isEdit) {
                if (!DatabaseTree.editBranch(MainConfigs.currentBranch, config)) {
                    DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong_please_try_again_later));
                    return;
                }
            } else {
                if (!DatabaseTree.createBranch(MainConfigs.currentBranch, config)) {
                    DialogUtils.oopsDialog(requireActivity(), getString(R.string.something_went_wrong_please_try_again_later));
                    return;
                }
            }

            RomOptionsDialog.requestRefreshVmList(requireActivity(), config.getId());
            dismiss();
        });

        binding.edNewName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // ignore
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // ignore
            }

            @Override
            public void afterTextChanged(Editable s) {
                isValid();
            }
        });

        binding.btnCancel.setOnClickListener(v -> dismiss());

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isAdded()) return;
            binding.edNewName.requestFocus();
            binding.edNewName.setSelection(Objects.requireNonNull(binding.edNewName.getText()).length());
            InputMethodManager imm = (InputMethodManager) requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showSoftInput(binding.edNewName, InputMethodManager.SHOW_IMPLICIT);
        }, 400);

        if (config != null)
            updateThumbnailViewer(config.getThumbnail());

        binding.ivIcon.setOnClickListener(v -> {
            if (!isPickedNewThumbnail && (config.getThumbnail().isEmpty() || !IOFileUtils.exists(config.getThumbnail()))) {
                thumbnailPicker.launch("image/*");
            } else {
                new com.anbui.elephant.dialog.AlertDialog()
                        .setIcon(R.drawable.photo_24px)
                        .setTitle(R.string.change_thumbnail)
                        .setMessage(R.string.do_you_want_to_change_or_remove)
                        .setOnPositiveButtonClicked(R.string.change, () -> thumbnailPicker.launch("image/*"))
                        .setOnNegativeButtonClicked(R.string.remove, () -> {
                            binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
                            binding.ivIcon.setImageResource(R.drawable.default_folder_thumbnail);
                            config.setThumbnail("");
                            isPickedNewThumbnail = true;
                            isValid();
                        })
                        .showDialog(requireActivity());
            }
        });

        if (!isEdit) {
            config = new DataItem();
            config.setId(DatabaseTree.getNewBranchId());
            binding.btnCreate.setEnabled(true);
        }

        return dialog;
    }

    void isValid() {
        String name = binding.edNewName.getText().toString().trim();
        if (isEdit) {
            binding.btnCreate.setEnabled(!(name.trim().equals(config.getName().trim()) && !isPickedNewThumbnail));
        } else {
            binding.btnCreate.setEnabled(!name.isEmpty());
        }
    }

    boolean isPickedNewThumbnail;

    private final ActivityResultLauncher<String> thumbnailPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                handleThumbnail(uri);
            });

    private void handleThumbnail(Uri uri) {
        ProgressDialog progressDialog = new ProgressDialog(requireActivity());
        progressDialog.show();
        new Thread(() -> {
            try {
                String tempThumbnailFile = DatabaseTree.getTempThumbnailPath(config.getId());
                ImageUtils.convertToPngForThumbnail(requireActivity(), uri, tempThumbnailFile);
                requireActivity().runOnUiThread(() -> {
                    updateThumbnailViewer(tempThumbnailFile);
                    isPickedNewThumbnail = true;
                    isValid();
                });
            } catch (Exception e) {
                DialogUtils.oopsDialog(requireActivity(), getString(R.string.unable_to_process_thumbnail_content));
            } finally {
                requireActivity().runOnUiThread(progressDialog::reset);
            }
        }).start();
    }

    private void updateThumbnailViewer(String path) {
        if (!isAdded()) return;

        if (!path.isEmpty()) {
            binding.ivAddThubnail.setImageResource(R.drawable.edit_24px);
            File imgFile = new File(path);

            if (imgFile.exists()) {
                Glide.with(this)
                        .load(imgFile)
                        .signature(new ObjectKey(imgFile.lastModified()))
                        .placeholder(R.drawable.default_folder_thumbnail)
                        .error(R.drawable.default_folder_thumbnail)
                        .into(binding.ivIcon);
            } else {
                binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
                binding.ivIcon.setImageResource(R.drawable.default_folder_thumbnail);
            }

            config.setThumbnail(DatabaseTree.getThumbnailPath(config.getId()));
        } else {
            binding.ivAddThubnail.setImageResource(R.drawable.add_24px);
        }
    }

    void save() {
        config.setName(binding.edNewName.getText().toString().trim());
        if (config.getThumbnail().isEmpty())
            IOFileUtils.delete(DatabaseTree.getThumbnailPath(config.getId()));
    }
}

