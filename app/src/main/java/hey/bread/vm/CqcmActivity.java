package hey.bread.vm;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ui.WindowInsetsUtils;
import com.anbui.elephant.utils.ui.WindowUtils;
import com.anbui.elephant.verify.AnBuiVerifier;
import com.anbui.elephant.verify.ParamNotebookVerifier;

import java.util.Objects;

import hey.bread.vm.main.MainActivity;
import hey.bread.vm.main.core.PendingCommand;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.PermissionUtils;
import hey.bread.vm.utils.TextUtils;
import hey.bread.vm.utils.UIUtils;

public class CqcmActivity extends AppCompatActivity {
    private final String TAG = "CqcmActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!PermissionUtils.storagepermission(this, false)) {
            WindowUtils.edgeToEdge(this);
            setContentView(R.layout.activity_cqcm);
            WindowInsetsUtils.setOnApplyListener(findViewById(R.id.main));

            Button buttonallow = findViewById(R.id.buttonallow);
            buttonallow.setOnClickListener(v -> {
                if (shouldShowRequestPermissionRationale(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                    Toast.makeText(getApplicationContext(), getResources().getString(R.string.find_and_allow_access_to_storage_in_settings), Toast.LENGTH_LONG).show();
                } else {
                    ActivityCompat.requestPermissions(CqcmActivity.this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1000);
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        Log.i("CqcmActivity", "Checking access to storage...");
        if (!PermissionUtils.storagepermission(this,false)) return;

        if (getIntent().hasExtra("rom") && getIntent().getStringExtra("rom") != null) {
            if (!AnBuiVerifier.verify(this)) {
                Toast.makeText(getApplicationContext(), "Cannot continue due to an invalid source.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            if (IOFileUtils.exists(Objects.requireNonNull(getIntent().getStringExtra("rom")))) {
                PendingCommand.rom = getIntent().getStringExtra("rom");
                openMainActivity();
            } else {
                Toast.makeText(getApplicationContext(), "Cannot continue due to an invalid file.", Toast.LENGTH_LONG).show();
                finish();

            }
            return;
        }

        if (!ParamNotebookVerifier.verify(this)) {
            Toast.makeText(getApplicationContext(), "Cannot continue due to an invalid source.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (getIntent().hasExtra("command")) {
            runCommand(getIntent().getStringExtra("command"));
        } else {
            startAdd();
        }
    }

    private void startAdd() {
        if (!IOFileUtils.exists(AppConfig.romsdatajson)) {
            IOFileUtils.writeString(AppConfig.romsdatajson, "[]");
        }

        if (JSONUtils.isValidFromFile(AppConfig.romsdatajson)) {
            if (getIntent().hasExtra("content")) {
                PendingCommand.vmId = getIntent().getStringExtra("vmId");
                PendingCommand.vmConfig = getIntent().getStringExtra("content");
                PendingCommand.paramsNotebookConfig = getIntent().getStringExtra("cqcmcontent");
                PendingCommand.forceCreate = getIntent().getBooleanExtra("forceCreateNew", false);
            } else {
                Toast.makeText(getApplicationContext(), "There is no data about the new virtual machine to create.", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(getApplicationContext(), "The virtual machine list data is corrupted and new virtual machines cannot be added right now.", Toast.LENGTH_LONG).show();
        }

        openMainActivity();
    }

    private void runCommand(String _command) {
        Log.i(TAG, "runCommand: " + TextUtils.redactSecrets(_command));

        PendingCommand.command = _command;

        openMainActivity();
    }

    void openMainActivity() {
        AppConfig.forceDisableQuickLaunch = true;
        if (!MainActivity.isActivate) {
            startActivity(new Intent(this, SplashActivity.class));
        } else {
            Intent intent = new Intent();
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            intent.setClass(this, MainActivity.class);
            startActivity(intent);
        }
        finish();
    }
}