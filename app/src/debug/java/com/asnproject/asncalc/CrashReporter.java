package com.asnproject.asncalc;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Process;
import android.util.Log;

/** Khusus debug: menangkap crash dan menampilkannya di CrashActivity (proses terpisah). */
public class CrashReporter extends Application {
    static final String EXTRA_TRACE = "trace";
    private static final int MAX_LENGTH = 50000;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            Log.e("ASNCalcCrash", "Crash", error);
            try {
                // Cegah perulangan bila layar crash itu sendiri yang gagal.
                for (StackTraceElement element : error.getStackTrace()) {
                    if (element.getClassName().startsWith(CrashActivity.class.getName())) {
                        previous.uncaughtException(thread, error);
                        return;
                    }
                }
                String report = "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                        + Build.MANUFACTURER + " " + Build.MODEL + "\n\n"
                        + Log.getStackTraceString(error);
                if (report.length() > MAX_LENGTH) report = report.substring(0, MAX_LENGTH);
                startActivity(new Intent(this, CrashActivity.class)
                        .putExtra(EXTRA_TRACE, report)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                Process.killProcess(Process.myPid());
                System.exit(10);
            } catch (Throwable failure) {
                previous.uncaughtException(thread, error);
            }
        });
    }
}
