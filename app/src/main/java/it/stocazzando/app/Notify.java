package it.stocazzando.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

final class Notify {
    static final int JOB=5013;
    static final String CHANNEL="sto-cazzate";
    static void schedule(Context c){
        // Background notifications must never prevent the activity from starting.
        if(!Store.prefs(c).getBoolean("notifications",true)||Store.sessions(c).isEmpty())return;
        try{
            JobScheduler js=c.getSystemService(JobScheduler.class);
            if(js!=null&&js.getPendingJob(JOB)==null){
                JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,SyncJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).build();
                if(js.schedule(job)!=JobScheduler.RESULT_SUCCESS) android.util.Log.w("StoCazzando","Background sync not scheduled");
            }
        }catch(RuntimeException e){android.util.Log.w("StoCazzando","Optional background sync unavailable",e);}
    }
    static void cancel(Context c){try{JobScheduler js=c.getSystemService(JobScheduler.class);if(js!=null)js.cancel(JOB);}catch(RuntimeException e){android.util.Log.w("StoCazzando","Unable to cancel background sync",e);}}
    static synchronized void check(Context c,JSONObject session,JSONObject state,boolean foreground){
        if(!Store.prefs(c).getBoolean("notifications",true))return;
        String id=session.optString("id"),key="seen_"+id;
        long last=Store.prefs(c).getLong(key,0),now=state.optLong("serverTime",System.currentTimeMillis());
        JSONArray events=state.optJSONArray("events");
        int count=0;String actor="";
        if(events!=null&&last>0)for(int i=0;i<events.length();i++){
            JSONObject e=events.optJSONObject(i);if(e==null)continue;
            if(e.optString("target").equals(id)&&!e.optString("actor").equals(id)&&e.optLong("created_at")>last&&e.optInt("blocked")==0){count++;actor=e.optString("actor_name");}
        }
        Store.prefs(c).edit().putLong(key,Math.max(now,last)).apply();
        if(count==0||foreground)return;
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm==null)return;
        try{
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Sto cazzate ricevute",NotificationManager.IMPORTANCE_DEFAULT));
        Intent i=new Intent(c,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String msg=count==1?actor+" ti ha sto cazzato!":"Hai ricevuto "+count+" nuove sto cazzate!";
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle("⚡ STO CAZZANDO").setContentText(msg).setContentIntent(pi).setAutoCancel(true).build();
        nm.notify(id.hashCode(),n);
        }catch(RuntimeException e){android.util.Log.w("StoCazzando","Optional notification unavailable",e);}
    }
}
