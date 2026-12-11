package com.opensource.kidstvlauncher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.*;
import android.app.Activity;
import java.util.List;

public class MainActivity extends Activity {
    private TextView modeText;
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        modeText = new TextView(this);
        modeText.setText("Mode: " + prefs.getString("mode", "adult"));
        modeText.setTextSize(24);
        root.addView(modeText);

        Button toggle = new Button(this);
        toggle.setText("Switch adult / kid mode");
        toggle.setOnClickListener(v -> askPin());
        root.addView(toggle);

        TextView label = new TextView(this);
        label.setText("Installed apps");
        label.setTextSize(18);
        root.addView(label);

        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        for (ResolveInfo info : apps) {
            Button app = new Button(this);
            app.setText(info.loadLabel(pm).toString());
            app.setOnClickListener(v -> {
                if ("kid".equals(prefs.getString("mode", "adult"))) {
                    Toast.makeText(this, "Kid mode: ask a parent to switch modes", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent launch = pm.getLaunchIntentForPackage(info.activityInfo.packageName);
                if (launch != null) startActivity(launch);
            });
            root.addView(app);
        }
        setContentView(root);
        if ("kid".equals(prefs.getString("mode", "adult"))) {
            Intent gi = new Intent(this, GateService.class).setAction(GateService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(gi); else startService(gi);
        }
    }

    private void askPin() {
        EditText pin = new EditText(this);
        pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this).setTitle("Parent PIN").setView(pin)
            .setPositiveButton("Switch", (d, w) -> {
                if (!"1234".equals(pin.getText().toString())) { Toast.makeText(this,"Wrong PIN",Toast.LENGTH_SHORT).show(); return; }
                String next = "kid".equals(prefs.getString("mode","adult")) ? "adult" : "kid";
                prefs.edit().putString("mode", next).apply();
                modeText.setText("Mode: " + next);
                if ("kid".equals(next)) {
                    Intent gi = new Intent(this, GateService.class).setAction(GateService.ACTION_START);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(gi); else startService(gi);
                } else startService(new Intent(this, GateService.class).setAction(GateService.ACTION_STOP));
            }).setNegativeButton("Cancel", null).show();
    }
}
