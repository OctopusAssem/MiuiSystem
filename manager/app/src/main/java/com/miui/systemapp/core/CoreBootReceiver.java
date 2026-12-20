package com.miui.systemapp.core;

import static com.miui.systemapp.core.SysPreload.TAG;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class CoreBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        var action = intent.getAction();
        if (!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"com.miui.systemapp.core.LAUNCH".equals(action)) {
            return;
        }
        try {
            context.startService(new Intent(context, CoreService.class));
            Log.i(TAG, "CoreService started from boot action: " + action);
        } catch (Throwable e) {

            Log.e(TAG, "Failed to start CoreService from boot action: " + action, e);
        }
    }
}
