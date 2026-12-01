package ru.znanie.next;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** Durable background delivery for the encrypted Cloudflare event outbox. */
public final class CloudSyncWorker extends Worker {
    public CloudSyncWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        return CloudSyncClient.flushPendingNow(getApplicationContext())
            ? Result.success()
            : Result.retry();
    }
}
