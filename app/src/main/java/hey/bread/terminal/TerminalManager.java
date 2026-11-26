package hey.bread.terminal;

import android.app.Activity;
import android.content.Intent;

import com.anbui.elephant.dialog.AlertDialog;
import com.termux.app.TermuxActivity;

import hey.bread.vm.R;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.PermissionUtils;

public class TerminalManager {
    public static void openTerminal(Activity activity) {
        if (!PermissionUtils.postNotificationPermission(activity, true)) return;

        if (SettingsData.terminalWarning(activity)) {
            activity.startActivity(new Intent(activity, TermuxActivity.class));
        } else {
            new AlertDialog()
                    .setIcon(R.drawable.warning_48px)
                    .setTitle(R.string.warning)
                    .setMessage(R.string.terminal_warning_content)
                    .setOnPositiveButtonClicked(R.string.accept, () -> activity.startActivity(new Intent(activity, TermuxActivity.class)))
                    .setOnNegativeButtonClicked(R.string.accept_and_dont_show_again, () -> {
                        SettingsData.terminalWarning(activity, true);
                        activity.startActivity(new Intent(activity, TermuxActivity.class));
                    })
                    .setOnNeutralButtonClicked(R.string.close)
                    .setError(true)
                    .setEqualButtons(true)
                    .showDialog(activity);
        }
    }
}
