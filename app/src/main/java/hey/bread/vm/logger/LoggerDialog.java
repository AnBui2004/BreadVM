package hey.bread.vm.logger;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.atomic.AtomicBoolean;

import hey.bread.vm.databinding.BottomsheetdialogLoggerBinding;

public class LoggerDialog extends BottomSheetDialogFragment {
    final String TAG = "LoggerDialog";

    BottomsheetdialogLoggerBinding binding;

    AtomicBoolean isStop = new AtomicBoolean(false);
    Handler handlerUpdateLog = new Handler(Looper.getMainLooper());
    Runnable updateLogTask = () -> {

    };

    boolean fixTextColor = false;
    Runnable onDismiss;

    public void setFixTextColor(boolean fixTextColor) {
        this.fixTextColor = fixTextColor;
    }

    public void setOnDismiss (Runnable onDismiss) {
        this.onDismiss = onDismiss;
    }

    @NonNull
    @Override
    public BottomSheetDialog onCreateDialog(Bundle savedInstanceState) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireActivity());
        binding = BottomsheetdialogLoggerBinding.inflate(requireActivity().getLayoutInflater());
        dialog.setContentView(binding.getRoot());

        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });

        binding.btnClean.setOnClickListener(_v -> {
            BreadStatus.clearLog();
            binding.recyclerLog.getAdapter().notifyDataSetChanged();
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(requireActivity());
        LogsAdapter mLogAdapter = new LogsAdapter(layoutManager, requireActivity(), fixTextColor ? binding.tvTitle.getCurrentTextColor() : -1);
        binding.recyclerLog.setAdapter(mLogAdapter);
        binding.recyclerLog.setLayoutManager(layoutManager);
        mLogAdapter.scrollToLastPosition();

        try {
            Process process = Runtime.getRuntime().exec("logcat -e");
            BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            Process process2 = Runtime.getRuntime().exec("logcat -w");
            BufferedReader bufferedReader2 = new BufferedReader(
                    new InputStreamReader(process2.getInputStream()));


            updateLogTask = new Runnable() {
                @Override
                public void run() {
                    if (isStop.get()) return;

                    try {
                        if (bufferedReader.readLine() != null || bufferedReader2.readLine() != null) {
                            String logLine = bufferedReader.readLine();
                            String logLine2 = bufferedReader2.readLine();
                            BreadStatus.logError("<font color='red'>[E] " + logLine + "</font>");
                            BreadStatus.logError("<font color='#FFC107'>[W] " + logLine2 + "</font>");
                        }
                    } catch (IOException e) {
                        Log.e(TAG, "Log: ", e);
                    }
                    handlerUpdateLog.postDelayed(this, 1000);
                }
            };

            handlerUpdateLog.post(updateLogTask);
        } catch (IOException e) {
            Log.e(TAG, "Log: ", e);
        }

        return dialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        isStop.set(true);
        handlerUpdateLog.removeCallbacks(updateLogTask);
        if (onDismiss != null) onDismiss.run();
    }
}
