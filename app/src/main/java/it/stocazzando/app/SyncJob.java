package it.stocazzando.app;
import android.app.job.JobParameters;
import android.app.job.JobService;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class SyncJob extends JobService {
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    @Override public boolean onStartJob(JobParameters p){
        executor.execute(()->{
            boolean retry=false;
            try{if(Store.prefs(this).getBoolean("notifications",true))for(JSONObject s:Store.sessions(this)){
                if(!Store.hasSession(s))continue;
                JSONObject data=Api.request("state",s.optString("token"),new JSONObject());
                Notify.check(this,s,data,false);
            }}catch(Exception e){retry=true;}
            jobFinished(p,retry);
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){return true;}
    @Override public void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
