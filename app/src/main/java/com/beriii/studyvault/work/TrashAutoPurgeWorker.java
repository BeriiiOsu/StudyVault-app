package com.beriii.studyvault.work;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.beriii.studyvault.controller.NoteController;
import com.beriii.studyvault.model.db.Database;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class TrashAutoPurgeWorker extends Worker {

    public static final String UNIQUE_NAME = "studyvault_trash_purge";
    private static final String TAG = "TrashAutoPurgeWorker";

    public TrashAutoPurgeWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Context ctx = getApplicationContext();
            Database db = Database.getInstance(ctx);
            NoteController controller = new NoteController(db);
            List<Long> purgedIds = controller.purgeExpiredTrashSync();
            Log.i(TAG, "Purged " + purgedIds.size() + " expired trash notes");
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "Trash purge failed", e);
            return Result.retry();
        }
    }

    public static void schedule(@NonNull Context context) {
        Constraints constraints = new Constraints.Builder().build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                TrashAutoPurgeWorker.class, 24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }
}
