package hey.bread.vm;

import static android.os.Build.VERSION.SDK_INT;
import static hey.bread.vm.x11.CmdEntryPoint.ACTION_START;
import static hey.bread.vm.x11.LoriePreferences.ACTION_PREFERENCES_CHANGED;


import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.IBinder;
import android.os.RemoteException;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import android.view.Display;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.NotificationCompat;
import androidx.core.os.LocaleListCompat;
import androidx.preference.PreferenceManager;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.utils.PackageUtils;
import com.google.android.material.color.DynamicColors;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.GmsChecker;
import hey.bread.vm.utils.UIUtils;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import hey.bread.vm.crashtracker.CrashHandler;
import hey.bread.vm.x11.CmdEntryPoint;
import hey.bread.vm.x11.ICmdEntryInterface;
import hey.bread.vm.x11.Prefs;
import hey.bread.vm.x11.X11Activity;
import hey.bread.vm.x11.input.TouchInputHandler;

public class BreadVmApplication extends Application {
    public static BreadVmApplication appContext;
    private static WeakReference<Context> context;

    public static Context getContext() {
        return context.get();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = this;
        context = new WeakReference<>(getApplicationContext());

        Thread.setDefaultUncaughtExceptionHandler(
                new CrashHandler(this)
        );

        try {
            Class.forName("android.os.AsyncTask");
        } catch (Throwable ignore) {
            // ignored
        }
        setupTheme();
        setupLocale();

//        Locale locale = Locale.getDefault();
//        String language = locale.getLanguage();

//		if (language.contains("ar")) {
//			overrideFont("DEFAULT", R.font.cairo_regular);
//		} else {
//			overrideFont("DEFAULT", R.font.gilroy);
//		}
        setupAppConfig(getApplicationContext());

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPreCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
                if (MainSettingsManager.getDynamicColor(activity))
                    DynamicColors.applyToActivityIfAvailable(activity);
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });

        if (BuildConfig.DEBUG || !SettingsData.sendDiagnosticData(this)) {
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(false);
        } else {
            FirebaseCrashlytics.getInstance().log("App started: " + AppConfig.appVersion);
        }

        if (GmsChecker.isAvailable(this)) {
            AppConfig.isGmsAvailable = true;

            if (!BuildConfig.DEBUG & SettingsData.sendActivityData(this)) {
                FirebaseAnalytics.getInstance(this).logEvent(FirebaseAnalytics.Event.APP_OPEN, null);
            } else {
                FirebaseAnalytics.getInstance(this).setAnalyticsCollectionEnabled(false);
            }
        } else if (!BuildConfig.DEBUG && SettingsData.sendDiagnosticData(this)) {
            FirebaseCrashlytics.getInstance().log("Device does not support GMS.");
        }
    }

    private void setupTheme() {
        UIUtils.setDarkOrLight(MainSettingsManager.getTheme(this));

//        if (MainSettingsManager.getDynamicColor(this))
//            DynamicColors.applyToActivitiesIfAvailable(this);

//        setTheme(R.style.AppTheme);
    }

    private void setupLocale() {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        String languageCode = sharedPreferences.getString("language", "");

        if (!languageCode.isEmpty()) {
            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(languageCode)
            );
        } else {
            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.getEmptyLocaleList()
            );
        }
    }

    public static Context getApp() {
        return appContext;
    }

    private void setupAppConfig(Context _context) {
        AppConfig.appVersion = PackageUtils.versionName(_context);
        AppConfig.appVersionCode = PackageUtils.versionCode(_context);
        AppConfig.internalDataDirPath = getFilesDir().getPath() + "/";
        AppConfig.basefiledir = AppConfig.datadirpath(_context) + AppConfig.basefiledir;
        AppConfig.maindirpath = FileUtils.getExternalFilesDirectory(_context).getPath() + "/";
        AppConfig.sharedFolder = AppConfig.maindirpath + AppConfig.sharedFolder;
        AppConfig.romsdatajson = AppConfig.maindirpath + AppConfig.romsdatajson;
        AppConfig.vmTree = AppConfig.maindirpath + AppConfig.vmTree;
        AppConfig.vmTreeThumbnail = AppConfig.maindirpath + AppConfig.vmTreeThumbnail;
        AppConfig.vmTreeBackup = AppConfig.maindirpath + AppConfig.vmTreeBackup;
        AppConfig.vmFolder = AppConfig.maindirpath + AppConfig.vmFolder;
        AppConfig.recyclebin = AppConfig.maindirpath + AppConfig.recyclebin;
        AppConfig.lastCrashLogPath = AppConfig.internalDataDirPath + AppConfig.lastCrashLogPath;

        Config.cacheDir = _context.getCacheDir().getAbsolutePath();
        Config.storagedir = Environment.getExternalStorageDirectory().toString();

        ElephantConfigs.setDatabaseFolder(AppConfig.maindirpath);
        ElephantConfigs.setDatabaseFile(AppConfig.romsdatajson);
    }

    // X11
    public static final int NOTIFICATION_ID = 7892;
    public Prefs builtInPrefs;
    public Prefs secondaryPrefs;
    public NotificationManager notificationManager;
    public final Map<String, IBinder> pendingConnections = new HashMap<>();

    private Notification baseNotification;

    private final SharedPreferences.OnSharedPreferenceChangeListener preferencesChangedListener = (__, key) -> {
        for (X11Activity activity : X11Activity.getInstances())
            activity.onPreferencesChanged(key);
    };

    @SuppressLint("ObsoleteSdkInt")
    public void initX11() {
        if (builtInPrefs != null && secondaryPrefs != null) return;

        // A platform-supplied Context can identify as the host app's package in sharedUid builds.
        Context prefsCtx = this;
        if (!BuildConfig.APPLICATION_ID.equals(getPackageName())) {
            try {
                prefsCtx = createPackageContext(BuildConfig.APPLICATION_ID, 0);
            } catch (PackageManager.NameNotFoundException e) {
                throw new RuntimeException(e);
            }
        }

        builtInPrefs = new Prefs();
        secondaryPrefs = new Prefs();

        builtInPrefs.attach(prefsCtx, PreferenceManager.getDefaultSharedPreferences(prefsCtx));
        secondaryPrefs.attach(prefsCtx, prefsCtx.getSharedPreferences("secondary", Context.MODE_PRIVATE));

        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        builtInPrefs.get().registerOnSharedPreferenceChangeListener(preferencesChangedListener);
        secondaryPrefs.get().registerOnSharedPreferenceChangeListener(preferencesChangedListener);

        String channelId = getResources().getString(R.string.app_name);
        if (SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, channelId, NotificationManager.IMPORTANCE_HIGH);
            channel.setImportance(NotificationManager.IMPORTANCE_HIGH);
            channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            if (SDK_INT >= Build.VERSION_CODES.Q)
                channel.setAllowBubbles(false);
            notificationManager.createNotificationChannel(channel);
        }

        // The parts of the notification that don't depend on preferences, built once and reused as a template.
        baseNotification = new NotificationCompat.Builder(this, channelId)
                .setContentTitle("Termux:X11")
                .setSmallIcon(R.drawable.bread_vm_24px)
                .setContentText(getResources().getText(R.string.lorie_notification_content_text))
                .setOngoing(true)
                .setPriority(Notification.PRIORITY_MAX)
                .setSilent(true)
                .setShowWhen(false)
                .setColor(0xFF607D8B)
                .build();
    }

    /** Picks builtInPrefs or secondaryPrefs depending on which display ctx's window is on. */
    public Prefs getPrefs(Context ctx) {
        boolean isSecondaryDisplay = ((WindowManager) ctx.getSystemService(WINDOW_SERVICE))
                .getDefaultDisplay().getDisplayId() != Display.DEFAULT_DISPLAY;
        return (isSecondaryDisplay && builtInPrefs.storeSecondaryDisplayPreferencesSeparately.get())
                ? secondaryPrefs : builtInPrefs;
    }

    public void onActivityResumed(X11Activity activity) {
        notificationManager.notify(NOTIFICATION_ID, buildNotification(activity));
    }

    public void onActivityPaused() {
        notificationManager.cancel(NOTIFICATION_ID);
    }

    public void refreshNotificationIfShown() {
        X11Activity activity = X11Activity.getFocusedOrAnyInstance();
        if (activity == null)
            return;
        for (StatusBarNotification notification : notificationManager.getActiveNotifications())
            if (notification.getId() == NOTIFICATION_ID) {
                notificationManager.notify(NOTIFICATION_ID, buildNotification(activity));
                return;
            }
    }

    @SuppressLint("ObsoleteSdkInt")
    private Notification buildNotification(X11Activity activity) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, baseNotification).setSilent(true);
        return TouchInputHandler.setupNotification(activity, activity.prefs, builder).build();
    }

    public void onBroadcastReceive(Intent intent) {
        String action = intent.getAction();
        String extraTag = ACTION_START.equals(action) || X11Activity.ACTION_STOP.equals(action) || X11Activity.ACTION_CUSTOM.equals(action)
                ? intent.getStringExtra(CmdEntryPoint.EXTRA_DOCUMENT_TAG) : null;
        String tag = extraTag == null ? "" : extraTag;
        X11Activity activity = X11Activity.getInstance(tag);
        if (activity != null)
            activity.prefs = getPrefs(activity);

        switch (action == null ? "" : action) {
            case ACTION_START: {
                Bundle bundle = intent.getBundleExtra(null);
                IBinder binder = bundle == null ? null : bundle.getBinder(null);
                if (binder == null)
                    break;

                IBinder activeService = activity != null && activity.service != null ? activity.service.asBinder() : null;
                IBinder pendingConnection = pendingConnections.get(tag);
                boolean sameConnection = binder.equals(activeService) || binder.equals(pendingConnection);
                if (!sameConnection && ((activeService != null && activeService.isBinderAlive()) || (pendingConnection != null && pendingConnection.isBinderAlive()))) {
                    try {
                        ICmdEntryInterface.Stub.asInterface(binder).reportFatalError("Termux:X11 already has an active X server connection.");
                    } catch (RemoteException ignored) {}
                    break;
                }

                try {
                    if (!sameConnection) {
                        WeakReference<IBinder> binderRef = new WeakReference<>(binder);
                        binder.linkToDeath(() -> {
                            IBinder deadBinder = binderRef.get();
                            if (deadBinder != null)
                                onConnectionDied(tag, deadBinder);
                        }, 0);
                    }
                } catch (RemoteException ignored) {}

                if (activity != null) {
                    try {
                        Log.v("BreadVmApplication", "Got new ACTION_START intent");
                        activity.connectToService(binder);
                    } catch (Exception e) {
                        Log.e("BreadVmApplication", "Something went wrong while we extracted connection details from binder.", e);
                    }
                } else {
                    pendingConnections.put(tag, binder);
                }
                break;
            }
            case X11Activity.ACTION_STOP:
                if (activity != null)
                    activity.finishAffinity();
                break;
            case ACTION_PREFERENCES_CHANGED:
                for (X11Activity a : X11Activity.getInstances()) {
                    a.prefs = getPrefs(a);
                    a.onPreferencesChanged(intent.getStringExtra("key"));
                }
                break;
            case X11Activity.ACTION_CUSTOM:
                Log.d("ACTION_CUSTOM", "action " + intent.getStringExtra("what"));
                if (activity != null)
                    if (SDK_INT >= Build.VERSION_CODES.N) {
                        activity.mInputHandler.extractUserActionFromPreferences(activity.prefs, intent.getStringExtra("what")).accept(0, true);
                    }
                break;
        }

        if (activity == null && !ACTION_START.equals(action) && !ACTION_PREFERENCES_CHANGED.equals(action))
            Log.w("BreadVmApplication", "Got " + action + " but no X11Activity instance in this process");
    }

    private void onConnectionDied(String tag, IBinder binder) {
        pendingConnections.remove(tag, binder);

        X11Activity activity = X11Activity.getInstance(tag);
        if (activity != null && activity.service != null && activity.service.asBinder() == binder)
            activity.disconnectService();
    }

    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            ((BreadVmApplication) context.getApplicationContext()).onBroadcastReceive(intent);
        }
    }
}
