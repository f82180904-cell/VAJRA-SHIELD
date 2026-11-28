package com.myjarvis.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** AlarmManager yahan jagata hai. */
public class TaskReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int id = intent.getIntExtra("id", -1);
        try {
            context.startForegroundService(new Intent(context, TaskService.class).putExtra("id", id));
        } catch (Exception e) {
            Scheduler.fire(context.getApplicationContext(), id);
        }
    }
}
