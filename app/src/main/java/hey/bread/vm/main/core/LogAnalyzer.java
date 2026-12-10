package hey.bread.vm.main.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.MainService;
import hey.bread.vm.R;
import hey.bread.vm.SplashActivity;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.settings.X11DisplaySettingsActivity;
import hey.bread.vm.utils.DialogUtils;

public class LogAnalyzer {
    public static boolean isStopedWithError = false;
    public static boolean isTryAgain = false;

    public static boolean isError(String vmId, @NonNull String _command, String _result, Context _activity) {
        if (!_command.contains("qemu-system")) {
            isStopedWithError = false;
            return false;
        }

        if (_command.contains("qemu-system") && _result.contains("Killed")) {
            isStopedWithError = true;
            return true;
        }
        //Error code: PROOT_IS_MISSING_0
        if (_result.contains("proot\": error=2,")) {
            new AlertDialog()
                    .setIcon(R.drawable.build_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(R.string.error_PROOT_IS_MISSING_0)
                    .setOnPositiveButtonClicked(R.string.continuetext, () -> {
                        MainActivity.isActivate = false;
                        IOFileUtils.delete(_activity.getFilesDir().getAbsolutePath() + "/data");
                        IOFileUtils.delete(_activity.getFilesDir().getAbsolutePath() + "/distro");
                        IOFileUtils.delete(_activity.getFilesDir().getAbsolutePath() + "/usr");
                        Intent intent = new Intent();
                        intent.setClass(_activity, SplashActivity.class);
                        _activity.startActivity(intent);
                    })
                    .setOnNegativeButtonClicked(R.string.cancel)
                    .setError(true)
                    .showDialog((Activity) _activity);
            isStopedWithError = true;
        } else if (_result.contains(") exists") && _result.contains("drive with bus")) {
            //Error code: DRIVE_INDEX_0_EXISTS
            new AlertDialog()
                    .setIcon(R.drawable.hard_drive_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(_activity.getString(R.string.error_DRIVE_INDEX_0_EXISTS) + "\n\n" + _result)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .showDialog((Activity) _activity);
            isStopedWithError = true;
        } else if (_result.contains("gtk initialization failed") || _result.contains("x11 not available")) {
            //Error code: X11_NOT_AVAILABLE
            new AlertDialog()
                    .setIcon(R.drawable.cast_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(R.string.error_X11_NOT_AVAILABLE)
                    .setOnPositiveButtonClicked(R.string.switch_to_vnc, () -> {
                        MainSettingsManager.setVmUi(_activity, "VNC");
                        new AlertDialog()
                                .setIcon(R.drawable.check_24px)
                                .setTitle(R.string.done)
                                .setMessage(R.string.switched_to_VNC)
                                .setOnPositiveButtonClicked(R.string.ok)
                                .showDialog((Activity) _activity);
                    })
                    .setOnNegativeButtonClicked(R.string.cancel)
                    .showDialog((Activity) _activity);
            isStopedWithError = true;
        } else if (_result.contains("Couldn't connect to XServer")) {
            if (isTryAgain) {
                new AlertDialog()
                        .setIcon(R.drawable.cast_warning_24px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(_activity.getString(R.string.x11_display_cannot_be_used_at_this_time_content) + "\n\n" + _result)
                        .setOnPositiveButtonClicked(R.string.ok)
                        .showDialog((Activity) _activity);
                _activity.stopService(new Intent(_activity, MainService.class));
                isStopedWithError = true;
                isTryAgain = false;
            } else {
                MainStartVM.startTryAgain(_activity);
                isTryAgain = true;
            }
        } else if (_result.contains("opengl is not available")) {
            new AlertDialog()
                    .setIcon(R.drawable.desktop_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(_activity.getResources().getString(R.string.qemu_opengl_is_not_available_content) + "\n\n" + _result)
                    .setOnPositiveButtonClicked(R.string.go_to_settings, () -> _activity.startActivity(new Intent(_activity, X11DisplaySettingsActivity.class)))
                    .setOnNegativeButtonClicked(R.string.close)
                    .showDialog((Activity) _activity);
            isStopedWithError = true;
        } else if (_result.contains("No such file or directory")) {
            //Error code: NO_SUCH_FILE_OR_DIRECTORY
            new AlertDialog()
                    .setIcon(R.drawable.file_copy_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(_activity.getString(R.string.error_NO_SUCH_FILE_OR_DIRECTORY) + "\n\n" + _result)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .showDialog((Activity) _activity);
            _activity.stopService(new Intent(_activity, MainService.class));
            isStopedWithError = true;
        } else if (_result.contains("another process using")) {
            //Error code: ANOTHER_PROCESS_USING_IMAGE
            new AlertDialog()
                    .setIcon(R.drawable.file_copy_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(_activity.getString(R.string.error_ANOTHER_PROCESS_USING_IMAGE) + "\n\n" + _result)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .showDialog((Activity) _activity);
            _activity.stopService(new Intent(_activity, MainService.class));
            isStopedWithError = true;
        } else if (_result.contains("mesapt: invalid sdl display")) {
            new AlertDialog()
                    .setIcon(R.drawable.desktop_24px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(R.string.you_need_to_switch_to_sdl_to_use_3dfx)
                    .setOnPositiveButtonClicked(R.string.go_to_settings, () -> {
                        Intent intent = new Intent();
                        intent.setClass(_activity, X11DisplaySettingsActivity.class);
                        _activity.startActivity(intent);
                    })
                    .setOnNegativeButtonClicked(R.string.close)
                    .showDialog((Activity) _activity);
            return false;
        } else if (!_result.contains(MainStartVM.TAG_FINISHED_WITHOUT_ERROR)) {
            //Error code: UNKNOW_ERROR
            new AlertDialog()
                    .setIcon(R.drawable.error_96px)
                    .setTitle(R.string.problem_has_been_detected)
                    .setMessage(_activity.getString(R.string.vm_could_not_be_run_content) + "\n\n" + _result)
                    .setOnPositiveButtonClicked(R.string.ok)
                    .showDialog((Activity) _activity);
            _activity.stopService(new Intent(_activity, MainService.class));
            isStopedWithError = true;
        } else {
            isStopedWithError = false;
        }

        if (isStopedWithError) {
            MainStartVM.dismissDialog(vmId);
        }

        return isStopedWithError;
    }
}
