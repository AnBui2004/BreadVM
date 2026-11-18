package hey.bread.vm.creator.utils;

import android.app.Activity;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;

import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.TextUtils;
import com.anbui.elephant.zipper.Zipper;

import hey.bread.sevenzip.SevenZip;
import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogImportBinding;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.utils.FileUtils;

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

    Zipper curentZipper;
    SevenZip currentSevenZip;

    public interface ImporterCallback {
        void onCompleted();

        void onCanceled();

        void onError(Exception exception);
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
            cancel();
        });

        currentSevenZip = null;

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

        if (binding.icon.getTranslationY() != 0) {
            binding.icon.setTranslationY(binding.icon.getHeight() * (mode == EXPORT_MODE ? 1.5f : -1.5f));
            binding.icon.setScaleX(1);
            binding.icon.setScaleY(1);
        }

        binding.icon.animate().translationY(binding.icon.getHeight() * (mode == EXPORT_MODE ? -1.5f : 1.5f)).scaleX(0.75f).scaleY(0.75f).setDuration(binding.icon.getTranslationY() == 0 ? 1500 : 3000).withEndAction(this::startAnimation).start();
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
            if (callback != null) callback.onError(new Exception("Invalid id"));
            return;
        }

        if (fileSource == null) {
            if (callback != null) callback.onError(new Exception("Invalid zip file"));
            return;
        } else if (fileSource instanceof String filePath) {
            if (filePath.isEmpty()) {
                if (callback != null) callback.onError(new Exception("Invalid zip file"));
                return;
            }
        } else if (!(fileSource instanceof Uri)) {
            if (callback != null) callback.onError(new Exception("Invalid zip file"));
            return;
        }

        startAnimation();

        new Thread(() -> {
            if (fileSource instanceof String filePath) {
                // It can be used for both 7z and zip.
                SevenZip sevenZip = new SevenZip(requireActivity());
                sevenZip.view(filePath, new SevenZip.SevenZipCallback() {
                    @Override
                    public void onRunning(String newLine, int progress) {

                    }

                    @Override
                    public void onFinished(String log, int status) {
                        new Handler(Looper.getMainLooper()).post(() -> {
                            if (isCancel) {
                                processCancel();
                                return;
                            }

                            if (status == sevenZip.SUCCESS && (log.contains(VmFileManager.CONFIG_FILE_NAME) || log.contains(VmFileManager.OLD_CONFIG_FILE_NAME))) {
                                processImportSevenZip(filePath);
                            } else {
                                if (callback != null) callback.onError(new Exception(log));
                                dismissDialog();
                            }
                        });

                    }

                    @Override
                    public void onError(Exception exception) {
                        new Handler(Looper.getMainLooper()).post(() -> {
                            if (callback != null) callback.onError(exception);
                            dismissDialog();
                        });
                    }
                });
            } else {
                Uri fileUri = (Uri) fileSource;

                // Try getting the actual file path to make handling the file easier.
                String finalPath = null;
                try {
                    finalPath = FileUtils.getPath(requireActivity(), fileUri);
                } catch (Exception ignored) { }

                if (finalPath != null && IOFileUtils.exists(finalPath)) {
                    fileSource = finalPath;
                    new Handler(Looper.getMainLooper()).post(this::processImport);
                    return;
                }

                curentZipper = new Zipper(activity, new Zipper.ZipperCallback() {
                    @Override
                    public void onChecking() {}

                    @Override
                    public void onProgress(long total, long processed, int progress) {
                        if (!isAdded()) return;
                        activity.runOnUiThread(() -> {
                            String statusContent;
                            if (progress == 0 || progress > 100) {
                                statusContent = activity.getString(R.string.importing);
                                binding.progressBar.setIndeterminate(true);
                            } else {
                                statusContent = activity.getString(R.string.completed) + " " + (progress < 0 ? TextUtils.getFormatSize(processed) : progress) + "%";

                                binding.progressBar.setIndeterminate(false);
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    binding.progressBar.setProgress(progress, true);
                                } else {
                                    binding.progressBar.setProgress(progress);
                                }
                            }
                            statusContent += "\n" + activity.getString(R.string.please_stay_here);

                            binding.tvTitle.setText(statusContent);
                        });
                    }

                    @Override
                    public void onCompleted() {
                        if (!isAdded()) return;
                        if (callback != null) callback.onCompleted();
                        dismissDialog();
                    }

                    @Override
                    public void onCancelled() {
                        if (!isAdded()) return;
                        processCancel();
                    }

                    @Override
                    public void onFailed(Exception exception) {
                        if (!isAdded()) return;
                        if (callback != null) callback.onError(exception);
                        dismissDialog();
                    }
                });

                curentZipper.extract(fileUri, directoryDir != null ? directoryDir : VmFileManager.getPath(vmId));
            }
        }).start();
    }

    void processImportSevenZip(String filePath) {
        SevenZip sevenZip = new SevenZip(requireActivity());
        sevenZip.extract(filePath, VmFileManager.getPath(vmId), new SevenZip.SevenZipCallback() {
            @Override
            public void onRunning(String newLine, int progress) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (progress > 0) {
                        binding.progressBar.setIndeterminate(false);
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                            binding.progressBar.setProgress(progress);
                        } else {
                            binding.progressBar.setProgress(progress, true);
                        }
                        binding.tvTitle.setText(getString(R.string.completed) + " " + progress + "%"
                                + "\n" + getString(R.string.please_stay_here));
                    }

                });
            }

            @Override
            public void onFinished(String log, int status) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (isCancel) {
                        processCancel();
                        return;
                    }
                    if (status == sevenZip.SUCCESS && callback != null) callback.onCompleted();
                    dismissDialog();
                });

            }

            @Override
            public void onError(Exception exception) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (isCancel) {
                        processCancel();
                        return;
                    }
                    if (callback != null) callback.onError(exception);
                    dismissDialog();
                });
            }
        });

        currentSevenZip = sevenZip;
    }

    public void startExport(String[] fileSource, Object fileDestination, ImporterCallback callback) {
        this.callback = callback;
        this.fileSource = fileSource;
        this.fileDestination = fileDestination;
        this.mode = EXPORT_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "importer_dialog");
    }

    public void processExport() {
        if (!isAdded()) return;

        if (!VmListManager.isValidId(vmId)) {
            if (callback != null) callback.onError(new Exception("Invalid id"));
            return;
        }

        if (fileSource == null || fileDestination == null) {
            if (callback != null) callback.onError(new Exception("Invalid file path"));
            return;
        } else if (fileSource instanceof String[] files) {
            if (files.length == 0) {
                if (callback != null) callback.onError(new Exception("No source file"));
                return;
            }
        } else {
            if (callback != null) callback.onError(new Exception("No source file"));
            return;
        }

        startAnimation();

        if (fileSource instanceof String[] files) {
            new Thread(() -> {
                if (fileDestination instanceof Uri uri) {
                    curentZipper = new Zipper(activity, new Zipper.ZipperCallback() {
                        @Override
                        public void onChecking() {}

                        @Override
                        public void onProgress(long total, long processed, int progress) {
                            if (!isAdded()) return;
                            activity.runOnUiThread(() -> {
                                String statusContent;
                                if (progress == 0 || progress > 100) {
                                    statusContent = activity.getString(R.string.exporting);
                                    binding.progressBar.setIndeterminate(true);
                                } else {
                                    statusContent = activity.getString(R.string.completed) + " " + progress + "%";

                                    binding.progressBar.setIndeterminate(false);
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                        binding.progressBar.setProgress(progress, true);
                                    } else {
                                        binding.progressBar.setProgress(progress);
                                    }
                                }
                                statusContent += "\n" + activity.getString(R.string.please_stay_here);

                                binding.tvTitle.setText(statusContent);
                            });
                        }

                        @Override
                        public void onCompleted() {
                            if (!isAdded()) return;
                            if (callback != null) callback.onCompleted();
                            dismissDialog();
                        }

                        @Override
                        public void onCancelled() {
                            if (!isAdded()) return;
                            processCancel();
                        }

                        @Override
                        public void onFailed(Exception exception) {
                            if (!isAdded()) return;
                            if (callback != null) callback.onError(new Exception(exception));
                            dismissDialog();
                        }
                    });

                    curentZipper.compress(files, uri);
                } else if (fileDestination instanceof String filePath) {
                    if (filePath.endsWith(".cvbi7")) {
                        SevenZip sevenZip = new SevenZip(requireActivity());
                        sevenZip.compress(filePath, files, new SevenZip.SevenZipCallback() {
                            @Override
                            public void onRunning(String newLine, int progress) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    if (progress > 0) {
                                        binding.progressBar.setIndeterminate(false);
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                                            binding.progressBar.setProgress(progress);
                                        } else {
                                            binding.progressBar.setProgress(progress, true);
                                        }
                                        binding.tvTitle.setText(getString(R.string.completed) + " " + progress + "%"
                                                + "\n" + getString(R.string.please_stay_here));
                                    }
                                });
                            }

                            @Override
                            public void onFinished(String log, int status) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    if (isCancel) {
                                        processCancel();
                                        return;
                                    }
                                    if (status == sevenZip.SUCCESS && callback != null) callback.onCompleted();
                                    dismissDialog();
                                });

                            }

                            @Override
                            public void onError(Exception exception) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    if (isCancel) {
                                        processCancel();
                                        return;
                                    }
                                    if (callback != null) callback.onError(new Exception(exception));
                                    dismissDialog();
                                });
                            }
                        });

                        currentSevenZip = sevenZip;
                    } else {
                        curentZipper = new Zipper(activity, new Zipper.ZipperCallback() {
                            @Override
                            public void onChecking() {}

                            @Override
                            public void onProgress(long total, long processed, int progress) {
                                if (!isAdded()) return;
                                activity.runOnUiThread(() -> {
                                    String statusContent;
                                    if (progress == 0 || progress > 100) {
                                        statusContent = activity.getString(R.string.exporting);
                                        binding.progressBar.setIndeterminate(true);
                                    } else {
                                        statusContent = activity.getString(R.string.completed) + " " + progress + "%";

                                        binding.progressBar.setIndeterminate(false);
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                            binding.progressBar.setProgress(progress, true);
                                        } else {
                                            binding.progressBar.setProgress(progress);
                                        }
                                    }
                                    statusContent += "\n" + activity.getString(R.string.please_stay_here);

                                    binding.tvTitle.setText(statusContent);
                                });
                            }

                            @Override
                            public void onCompleted() {
                                if (!isAdded()) return;
                                if (callback != null) callback.onCompleted();
                                dismissDialog();
                            }

                            @Override
                            public void onCancelled() {
                                if (!isAdded()) return;
                                processCancel();
                            }

                            @Override
                            public void onFailed(Exception exception) {
                                if (!isAdded()) return;
                                if (callback != null) callback.onError(new Exception(exception));
                                dismissDialog();
                            }
                        });

                        curentZipper.compress(files, filePath);
                    }
                }
            }).start();
        }
    }

    public void check(ImporterCallback thisCallback) {
        if (!isAdded()) return;

        if (!VmListManager.isValidId(vmId)) {
            if (thisCallback != null) thisCallback.onError(new Exception("Invalid id"));
            return;
        }

        if (fileSource != null && fileSource instanceof String filePath) {
            SevenZip sevenZip = new SevenZip(requireActivity());
            sevenZip.view(filePath, new SevenZip.SevenZipCallback() {
                @Override
                public void onRunning(String newLine, int progress) {

                }

                @Override
                public void onFinished(String log, int status) {
                    if (thisCallback != null) {
                        if (status == sevenZip.SUCCESS) {
                            thisCallback.onCompleted();
                        } else {
                            thisCallback.onError(new Exception(log));
                        }
                    }
                }

                @Override
                public void onError(Exception exception) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (isCancel) {
                            processCancel();
                            return;
                        }
                        if (thisCallback != null) callback.onError(exception);
                        dismissDialog();
                    });
                }
            });
        }
    }

    boolean isCancel = false;

    public void cancel() {
        isCancel = true;
        if (currentSevenZip != null) currentSevenZip.destroyProgress();
        if (curentZipper != null) curentZipper.breakNow();
        binding.icon.setImageResource(R.drawable.cleaning_services_24px);
        binding.tvTitle.setText(R.string.cleaning_up);
        binding.progressBar.setIndeterminate(true);
        binding.btnCancel.setVisibility(View.GONE);
    }

    public void processCancel() {
        if (mode == IMPORT_MODE) {
            IOFileUtils.delete(VmFileManager.quickGetPath(vmId));
        } else {
            if (fileDestination != null) {
                if (fileDestination instanceof Uri uri) {
                    IOFileUtils.delete(activity, uri);
                } else {
                    IOFileUtils.delete(fileDestination.toString());
                }
            }
        }

        dismissDialog();
        if (callback != null) callback.onCanceled();
    }

    public void dismissDialog() {
        currentSevenZip = null;

        if (!isAdded()) return;

        if (!isStateSaved()) {
            dismiss();
        } else {
            dismissAllowingStateLoss();
        }
    }
}
