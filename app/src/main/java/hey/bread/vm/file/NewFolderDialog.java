package hey.bread.vm.file;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import java.util.Objects;

import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogNewFolderBinding;

public class NewFolderDialog extends DialogFragment {
    DialogNewFolderBinding binding;
    NewFolderDialogCallback callback;
    String oldName;

    public NewFolderDialog(NewFolderDialogCallback callback) {
        this.callback = callback;
    }

    public NewFolderDialog(String oldName, NewFolderDialogCallback callback) {
        this.callback = callback;
        this.oldName = oldName;
    }

    public interface NewFolderDialogCallback {
        void onCreate(String folderName);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogNewFolderBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        if (oldName != null) {
            binding.tvTitle.setText(R.string.rename);
            binding.btnCreate.setText(R.string.rename);
            binding.edNewName.setText(oldName);
            binding.edNewName.setSelection(oldName.length());
        }

        binding.btnCreate.setOnClickListener(v -> {
            String folderName = binding.edNewName.getText().toString();
            if (!folderName.isEmpty()) {
                callback.onCreate(folderName);
                dismiss();
            }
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
                binding.btnCreate.setEnabled(!s.toString().isEmpty() && (oldName == null || !s.toString().equals(oldName)));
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

        return dialog;
    }
}
