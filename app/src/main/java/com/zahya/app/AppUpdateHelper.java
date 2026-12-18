package com.zahya.app;

import android.app.Activity;
import android.content.IntentSender;
import android.widget.Toast;

import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.gms.tasks.Task;

/**
 * Checks Google Play for an available app update. This works for builds
 * installed through Google Play; web content remains remotely updateable.
 */
public final class AppUpdateHelper {
    private static final int UPDATE_REQUEST_CODE = 7401;
    private static AppUpdateManager manager;

    private AppUpdateHelper() {}

    public static void checkForImmediateUpdate(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        manager = AppUpdateManagerFactory.create(activity.getApplicationContext());
        manager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                startImmediate(activity, info);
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

    private static void startImmediate(Activity activity, AppUpdateInfo info) {
        try {
            manager.startUpdateFlowForResult(info, AppUpdateType.IMMEDIATE, activity, UPDATE_REQUEST_CODE);
        } catch (IntentSender.SendIntentException | RuntimeException error) {
            Toast.makeText(activity, "تعذر بدء التحديث الآن. حاول مرة أخرى لاحقاً.", Toast.LENGTH_LONG).show();
        }
    }
}
