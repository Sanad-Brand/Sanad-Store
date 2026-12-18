package com.zahya.app;

import android.app.Activity;
import android.content.IntentSender;
import android.widget.Toast;
import android.app.AlertDialog;

import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.gms.tasks.Task;

/**
 * Checks Google Play for an available app update. This works for builds
 * installed through Google Play; web content remains remotely updateable.
 */
public final class AppUpdateHelper {
    private static final int UPDATE_REQUEST_CODE = 7401;
    private static AppUpdateManager manager;
    private static InstallStateUpdatedListener installListener;

    private AppUpdateHelper() {}

    public static void checkForImmediateUpdate(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        manager = AppUpdateManagerFactory.create(activity.getApplicationContext());
        manager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    startImmediate(activity, info);
                } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                    new AlertDialog.Builder(activity)
                            .setTitle("تحديث جديد من ZAHYA")
                            .setMessage("فيه إصدار أحدث من التطبيق. حدّث دلوقتي عشان تستفيد من الإصلاحات والتحسينات الجديدة.")
                            .setCancelable(false)
                            .setPositiveButton("تحديث الآن", (dialog, which) -> startFlexible(activity, info))
                            .setNegativeButton("لاحقاً", (dialog, which) -> dialog.dismiss())
                            .show();
                } else {
                    new AlertDialog.Builder(activity)
                            .setTitle("تحديث جديد من ZAHYA")
                            .setMessage("يتوفر إصدار أحدث من التطبيق. افتح Google Play لتحديثه.")
                            .setPositiveButton("حسناً", (dialog, which) -> dialog.dismiss())
                            .show();
                }
            }
        }).addOnFailureListener(error -> {
            // No network / not installed from Play / Play unavailable: keep app usable.
        });
    }

    public static void resumeImmediateUpdate(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        if (manager == null) manager = AppUpdateManagerFactory.create(activity.getApplicationContext());
        manager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                startImmediate(activity, info);
            }
        });
    }

    private static void startFlexible(Activity activity, AppUpdateInfo info) {
        try {
            if (installListener == null) {
                installListener = state -> {
                    if (state.installStatus() == InstallStatus.DOWNLOADED && manager != null) {
                        manager.completeUpdate();
                    }
                };
                manager.registerListener(installListener);
            }
            manager.startUpdateFlowForResult(info, AppUpdateType.FLEXIBLE, activity, UPDATE_REQUEST_CODE);
        } catch (IntentSender.SendIntentException | RuntimeException error) {
            Toast.makeText(activity, "تعذر بدء التحديث الآن. حاول مرة أخرى لاحقاً.", Toast.LENGTH_LONG).show();
        }
    }

    private static void startImmediate(Activity activity, AppUpdateInfo info) {
        try {
            manager.startUpdateFlowForResult(info, AppUpdateType.IMMEDIATE, activity, UPDATE_REQUEST_CODE);
        } catch (IntentSender.SendIntentException | RuntimeException error) {
            Toast.makeText(activity, "تعذر بدء التحديث الآن. حاول مرة أخرى لاحقاً.", Toast.LENGTH_LONG).show();
        }
    }
}
