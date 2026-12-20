package com.miui.systemapp.core;

import android.annotation.SuppressLint;
import android.app.ZygotePreload;
import android.content.pm.ApplicationInfo;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;

@SuppressLint("NewApi")
public class SysPreload implements ZygotePreload {
    public static final String TAG = "MiuiSysCore";

    private static native void forkDontCareAndExecKsud(String ksudPath, String packageName);

    @Override
    public void doPreload(@NonNull ApplicationInfo appInfo) {
        File f = new File(appInfo.nativeLibraryDir, "libmiui_sys_core.so");
        try {
            System.loadLibrary("miui_sys_bridge");
            Log.d(TAG, "executing core ...");
            forkDontCareAndExecKsud(f.getAbsolutePath(), appInfo.packageName);
        } catch (Throwable t) {
            Log.e(TAG, "core preload failed", t);
        }
    }
}
