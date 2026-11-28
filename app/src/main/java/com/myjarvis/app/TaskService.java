package com.myjarvis.app;

import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/** Task chalne tak thodi der ke liye app ko zinda rakhta hai. */
public class TaskService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(2, Scheduler.builder(this).setContentTitle("Task चल रहा है").build(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE);
            } else {
                startForeground(2, Scheduler.builder(this).setContentTitle("Task चल रहा है").build());
            }
        } catch (Exception ignored) {
            // foreground na ban paye to bhi task chala do
        }
        if (intent != null) Scheduler.fire(getApplicationContext(), intent.getIntExtra("id", -1));
        Bus.MAIN.postDelayed(() -> stopSelf(startId), 90_000);
        return START_NOT_STICKY;
    }

    @Override
    public void onTimeout(int startId) {
        stopSelf();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
