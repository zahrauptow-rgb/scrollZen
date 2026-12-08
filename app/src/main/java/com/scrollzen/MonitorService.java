package com.scrollzen;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.os.*;
import java.util.*;

public class MonitorService extends Service {
    private static final String CHANNEL="scrollzen_monitor";
    private static final int NOTIF_ID=71;
    private Handler handler;
    private Runnable checker;
    private String lastAlertKey="";
    @Override public void onCreate() {
        super.onCreate(); createChannel();
        startForeground(NOTIF_ID, notification("Surveillance activée — tes données restent sur ton téléphone."));
        handler=new Handler(Looper.getMainLooper());
        checker=new Runnable(){ public void run(){ checkUsage(); handler.postDelayed(this,30000); }};
        handler.post(checker);
    }
    private void createChannel() {
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"ScrollZen",NotificationManager.IMPORTANCE_DEFAULT));
    }
    private Notification notification(String message) {
        return new Notification.Builder(this,CHANNEL).setContentTitle("ScrollZen").setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setOngoing(true).build();
    }
    private void checkUsage() {
        try {
            UsageStatsManager usm=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();
            Calendar c=Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
            long start=c.getTimeInMillis();
            String foreground=foregroundPackage(usm,start,now);
            if(foreground==null || foreground.equals(getPackageName())) return;
            android.content.SharedPreferences p=getSharedPreferences("scrollzen",MODE_PRIVATE);
            if(!p.getBoolean("app_"+foreground,false)) return;
            long total=0;
            List<UsageStats> stats=usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,start,now);
            if(stats!=null) for(UsageStats s:stats) if(foreground.equals(s.getPackageName())) total=Math.max(total,s.getTotalTimeInForeground());
            int limit=p.getInt("threshold",30);
            if(total >= limit*60_000L) {
                String day=android.text.format.DateFormat.format("yyyyMMdd",now).toString();
                String key=day+"_"+foreground;
                if(!key.equals(lastAlertKey) && !p.getBoolean("alert_"+key,false)) {
                    lastAlertKey=key; p.edit().putBoolean("alert_"+key,true).apply();
                    String app=getApplicationLabel(foreground);
                    Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    PendingIntent pi=PendingIntent.getActivity(this,2,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                    Notification n=new Notification.Builder(this,CHANNEL).setContentTitle("Une pause consciente ?")
                        .setContentText("Tu as passé "+limit+" min ou plus sur "+app+". Est-ce toujours ton intention ?")
                        .setSmallIcon(android.R.drawable.ic_dialog_info).setAutoCancel(true).setContentIntent(pi).build();
                    ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(72,n);
                }
            }
        } catch(Exception ignored) { }
    }
    private String foregroundPackage(UsageStatsManager usm,long start,long end) {
        UsageEvents events=usm.queryEvents(Math.max(start,end-120000),end);
        UsageEvents.Event event=new UsageEvents.Event(); String current=null; long latest=0;
        while(events.hasNextEvent()) { events.getNextEvent(event);
            if(event.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND || event.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED) {
                if(event.getTimeStamp()>=latest){latest=event.getTimeStamp();current=event.getPackageName();}
            }
        }
        return current;
    }
    private String getApplicationLabel(String pkg) {
        try { return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString(); }
        catch(Exception e){return pkg;}
    }
    @Override public int onStartCommand(Intent i,int flags,int id){ return START_STICKY; }
    @Override public void onDestroy(){ if(handler!=null && checker!=null)handler.removeCallbacks(checker); super.onDestroy(); }
    @Override public IBinder onBind(Intent i){ return null; }
}
