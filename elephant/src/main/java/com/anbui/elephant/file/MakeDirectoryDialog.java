package com.anbui.elephant.file;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.anbui.elephant.R;
import com.anbui.elephant.databinding.ElephantDialogNewFolderBinding;

import java.util.Objects;

public class MakeDirectoryDialog extends DialogFragment {
    final String INVALID_CHARS_REGEX = ".*[\\\\/:*?\"<>|\\x00-\\x1F].*";

    ElephantDialogNewFolderBinding binding;
    MakeDirectoryDialogCallback callback;
    String oldName;

    public MakeDirectoryDialog(MakeDirectoryDialogCallback callback) {
        this.callback = callback;
    }

    public MakeDirectoryDialog(String oldName, MakeDirectoryDialogCallback callback) {
        this.callback = callback;
        this.oldName = oldName;
    }

    public interface MakeDirectoryDialogCallback {
        void onCreate(String folderName);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = ElephantDialogNewFolderBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        if (oldName != null) {
            binding.tvTitle.setText(R.string.rename);
            binding.btnCreate.setText(R.string.rename);
            binding.edNewName.setText(oldName);
            binding.edNewName.setSelection(oldName.length());
        }

        binding.btnCreate.setOnClickListener(v -> {
            String folderName = binding.edNewName.getText().toString().trim();
            if (isValid(folderName)) {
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
                binding.btnCreate.setEnabled(!s.toString().isEmpty() && isValid(s.toString()) && (oldName == null || !s.toString().equals(oldName)));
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

    boolean isValid(String name) {
        boolean isValid = !name.matches(INVALID_CHARS_REGEX);
        binding.tvError.setVisibility(!isValid ? View.VISIBLE : View.GONE);

        if (name.isEmpty()) return false;
        return isValid;
    }
}
