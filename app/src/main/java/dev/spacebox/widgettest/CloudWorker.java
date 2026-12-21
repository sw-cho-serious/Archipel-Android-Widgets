package dev.spacebox.widgettest;

import android.content.Context;
import androidx.work.*;

public final class CloudWorker extends Worker {
    public CloudWorker(Context context,WorkerParameters parameters){super(context,parameters);}
    @Override public Result doWork(){
        Cloud.sync(getApplicationContext(),this);
        return Result.success();
    }
}
