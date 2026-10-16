package hey.bread.vm.creator.utils;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;

import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogImportBinding;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.ZipUtils;

public class ImExporter extends DialogFragment {
    final int IMPORT_MODE = 0;
    final int EXPORT_MODE = 1;

    DialogImportBinding binding;

    int mode;

    Activity activity;
    String vmId;
    Object fileSource;
    Object fileDestination;
    String directoryDir;
    ImporterCallback callback;

    public interface ImporterCallback {
        void onCompleted();

        void onCanceled();

        void onError();
    }

    public ImExporter() {
    }

    public ImExporter(Activity activity, String vmId) {
        this.activity = activity;
        this.vmId = vmId;
    }

    public ImExporter(Activity activity, String vmId, String directoryDir) {
        this.activity = activity;
        this.vmId = vmId;
        this.directoryDir = directoryDir;
    }

    @NonNull
    @Override
    public AlertDialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogImportBinding.inflate(getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(binding.getRoot())
                .setCancelable(false)
                .create();

        setCancelable(false);

        binding.btnCancel.setOnClickListener(v -> {
            cancelImport();
        });

        if (mode == IMPORT_MODE) {
            processImport();
        } else {
            binding.icon.setImageResource(R.drawable.arrow_upward_24px);
            processExport();
        }

        return dialog;
    }

    public void startAnimation() {
        if (!isAdded()) return;
        if (binding.icon.getTranslationY() != 0)
            binding.icon.setTranslationY(binding.icon.getHeight() * (mode == EXPORT_MODE ? 1 : -1));
        binding.icon.animate().translationY(binding.icon.getHeight() * (mode == EXPORT_MODE ? -1 : 1)).setDuration(binding.icon.getTranslationY() == 0 ? 1500 : 3000).withEndAction(this::startAnimation).start();
    }

    public void startImport(Object fileSource, ImporterCallback callback) {
        this.callback = callback;
        this.fileSource = fileSource;
        this.mode = IMPORT_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "importer_dialog");
    }


    public void processImport() {
        if (!isAdded()) return;

        if (!VmListManager.isValidId(vmId)) {
            if (callback != null) callback.onError();
            return;
        }

        if (fileSource == null) {
            if (callback != null) callback.onError();
            return;
        } else if (fileSource instanceof String filePath) {
            if (filePath.isEmpty()) {
                if (callback != null) callback.onError();
                return;
            }
        } else if (!(fileSource instanceof Uri)) {
            if (callback != null) callback.onError();
            return;
        }

        startAnimation();

        new Thread(() -> {
            if (fileSource instanceof String filePath) {
                boolean result = ZipUtils.extract(
                        getActivity(),
                        filePath,
                        directoryDir != null ? directoryDir : VmFileManager.getPath(vmId),
                        binding.tvTitle,
                        binding.progressBar
                );

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isAdded()) return;

                    if (isCancel) {
                        processCancel();
                    } else if (result) {
                        if (callback != null) callback.onCompleted();
                        dismissDialog();
                    } else {
                        if (callback != null) callback.onError();
                        dismissDialog();
                    }
                });
            } else {
                Uri fileUri = (Uri) fileSource;
                boolean result = ZipUtils.extract(
                        getActivity(),
                        fileUri,
                        directoryDir != null ? directoryDir : VmFileManager.getPath(vmId),
                        binding.tvTitle,
                        binding.progressBar
                );

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isAdded()) return;

                    if (isCancel) {
                        processCancel();
                    } else if (result) {
                        if (callback != null) callback.onCompleted();
                        dismissDialog();
                    } else {
                        if (callback != null) callback.onError();
                        dismissDialog();
                    }
                });
            }
        }).start();
    }

    public void startExport(String[] fileSource, Uri fileDestination, ImporterCallback callback) {
        this.callback = callback;
        this.fileSource = fileSource;
        this.fileDestination = fileDestination;
        this.mode = EXPORT_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "importer_dialog");
    }

    public void processExport() {
        if (!isAdded()) return;

        if (!VmListManager.isValidId(vmId)) {
            if (callback != null) callback.onError();
            return;
        }

        if (fileSource == null || fileDestination == null) {
            if (callback != null) callback.onError();
            return;
        } else if (fileSource instanceof String[] files) {
            if (files.length == 0) {
                if (callback != null) callback.onError();
                return;
            }
        } else {
            if (callback != null) callback.onError();
            return;
        }

        startAnimation();

        if (fileSource instanceof String[] files) {
            new Thread(() -> {
                if (fileDestination instanceof Uri uri) {
                    boolean result = ZipUtils.compress(
                            getActivity(),
                            files,
                            uri,
                            binding.tvTitle,
                            binding.progressBar
                    );

                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (!isAdded()) return;

                        if (isCancel) {
                            processCancel();
                        } else if (result) {
                            if (callback != null) callback.onCompleted();
                            dismissDialog();
                        } else {
                            if (callback != null) callback.onError();
                            dismissDialog();
                        }
                    });
                } else if (fileDestination instanceof String filePath) {
                    boolean result = ZipUtils.compress(
                            getActivity(),
                            files,
                            filePath,
                            binding.tvTitle,
                            binding.progressBar
                    );

                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (!isAdded()) return;

                        if (isCancel) {
                            processCancel();
                        } else if (result) {
                            if (callback != null) callback.onCompleted();
                            dismissDialog();
                        } else {
                            if (callback != null) callback.onError();
                            dismissDialog();
                        }
                    });
                }
            }).start();
        }
    }

    boolean isCancel = false;

    public void cancelImport() {
        isCancel = true;
        ZipUtils.isBreak = true;
        binding.icon.setImageResource(R.drawable.cleaning_services_24px);
        binding.tvTitle.setText(R.string.cleaning_up);
        binding.progressBar.setIndeterminate(true);
        binding.btnCancel.setVisibility(View.GONE);
    }

    public void processCancel() {
        if (mode == IMPORT_MODE) {
            FileUtils.delete(VmFileManager.quickGetPath(vmId));
        } else {
            if (fileDestination != null) {
                if (fileDestination instanceof Uri uri) {
                    FileUtils.delete(activity, uri);
                } else {
                    FileUtils.delete(fileDestination.toString());
                }
            }
        }

        dismissDialog();
        if (callback != null) callback.onCanceled();
    }

    public void dismissDialog() {
        if (!isAdded()) return;

        if (!isStateSaved()) {
            dismiss();
        } else {
            dismissAllowingStateLoss();
        }
    }
}
