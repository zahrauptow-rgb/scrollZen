package com.scrollzen;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root, appList;
    private EditText thresholdInput;
    private final List<String> packages = new ArrayList<>();
    private final Map<String, CheckBox> checks = new LinkedHashMap<>();
    private android.content.SharedPreferences prefs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("scrollzen", MODE_PRIVATE);
        buildUi();
        loadApps();
        updatePermissionText();
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0, 8, 0, 8); return t;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 28); root.setBackgroundColor(Color.rgb(15,18,22));
        scroll.addView(root); setContentView(scroll);

        TextView logo = text("SCROLLZEN.", 22, Color.rgb(114,220,202)); logo.setGravity(Gravity.CENTER);
        root.addView(logo);
        TextView title = text("Ton attention t'appartient.", 25, Color.WHITE);
        title.setGravity(Gravity.CENTER); title.setPadding(0,18,0,6); root.addView(title);
        TextView desc = text("ScrollZen observe le temps passé dans les applications que tu choisis et t'envoie un rappel quand tu dépasses ta limite. Tes données restent sur ton téléphone.", 15, Color.LTGRAY);
        desc.setGravity(Gravity.CENTER); root.addView(desc);

        Button permission = button("1. Autoriser l'accès aux statistiques d'utilisation");
        permission.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        root.addView(permission);
        TextView hint = text("Dans les paramètres, trouve ScrollZen et active « Autoriser l'accès à l'utilisation ». Reviens ensuite ici.", 13, Color.GRAY);
        root.addView(hint);

        root.addView(text("2. Applications à surveiller", 19, Color.WHITE));
        root.addView(text("Sélectionne les applications où tu souhaites recevoir un rappel.", 13, Color.GRAY));
        appList = new LinearLayout(this); appList.setOrientation(LinearLayout.VERTICAL); root.addView(appList);

        root.addView(text("3. Limite quotidienne", 19, Color.WHITE));
        thresholdInput = new EditText(this); thresholdInput.setSingleLine(true);
        thresholdInput.setInputType(2); thresholdInput.setText(String.valueOf(prefs.getInt("threshold", 30)));
        thresholdInput.setHint("Minutes (ex. 30)"); thresholdInput.setTextColor(Color.WHITE);
        thresholdInput.setHintTextColor(Color.GRAY); thresholdInput.setPadding(16,12,16,12);
        thresholdInput.setBackgroundColor(Color.rgb(35,40,45)); root.addView(thresholdInput);

        Button start = button("Activer ScrollZen");
        start.setOnClickListener(v -> startMonitoring()); root.addView(start);
        Button stop = button("Mettre en pause");
        stop.setOnClickListener(v -> { prefs.edit().putBoolean("enabled",false).apply(); stopService(new Intent(this, MonitorService.class)); Toast.makeText(this,"ScrollZen est en pause.",Toast.LENGTH_SHORT).show(); });
        root.addView(stop);

        TextView privacy = text("Version prototype • Suivi local uniquement • Aucune donnée transmise", 12, Color.GRAY);
        privacy.setGravity(Gravity.CENTER); root.addView(privacy);
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setTextColor(Color.BLACK); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(114,220,202)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,14,0,8); b.setLayoutParams(lp); return b;
    }
    private void loadApps() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        apps.sort((a,b)->pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        for (ApplicationInfo app : apps) {
            if (app.packageName.equals(getPackageName())) continue;
            String label = pm.getApplicationLabel(app).toString();
            if (!isLaunchable(app.packageName)) continue;
            CheckBox cb = new CheckBox(this); cb.setText(label); cb.setTextColor(Color.WHITE);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.rgb(114,220,202)));
            cb.setTag(app.packageName);
            cb.setChecked(prefs.getBoolean("app_"+app.packageName, isLikelySocial(app.packageName, label)));
            checks.put(app.packageName, cb); appList.addView(cb);
        }
    }
    private boolean isLaunchable(String p) {
        return getPackageManager().getLaunchIntentForPackage(p) != null;
    }
    private boolean isLikelySocial(String p, String label) {
        String x=(p+" "+label).toLowerCase(Locale.ROOT);
        return x.contains("instagram")||x.contains("tiktok")||x.contains("youtube")||x.contains("facebook")||
               x.contains("twitter")||x.contains("snapchat")||x.contains("reddit")||x.contains("pinterest");
    }
    private boolean hasUsageAccess() {
        AppOpsManager ops=(AppOpsManager)getSystemService(Context.APP_OPS_SERVICE);
        int mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName());
        return mode==AppOpsManager.MODE_ALLOWED;
    }
    private void updatePermissionText() { }
    private void startMonitoring() {
        if (!hasUsageAccess()) {
            Toast.makeText(this,"Autorise d'abord l'accès aux statistiques d'utilisation.",Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); return;
        }
        int minutes=30;
        try { minutes=Math.max(1,Integer.parseInt(thresholdInput.getText().toString().trim())); }
        catch(Exception ignored) {}
        android.content.SharedPreferences.Editor e=prefs.edit().putInt("threshold",minutes);
        for (Map.Entry<String,CheckBox> entry:checks.entrySet()) e.putBoolean("app_"+entry.getKey(),entry.getValue().isChecked());
        e.putBoolean("enabled",true).apply();
        Intent service=new Intent(this,MonitorService.class);
        if (android.os.Build.VERSION.SDK_INT>=26) startForegroundService(service); else startService(service);
        Toast.makeText(this,"ScrollZen est activé.",Toast.LENGTH_SHORT).show();
    }
}
