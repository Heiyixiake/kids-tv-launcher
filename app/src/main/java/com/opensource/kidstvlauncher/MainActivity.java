package com.opensource.kidstvlauncher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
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
        toggle.setOnClickListener(v -> askPin("Parent PIN", () -> {
            String next = "kid".equals(prefs.getString("mode", "adult")) ? "adult" : "kid";
            prefs.edit().putString("mode", next).apply();
            modeText.setText("Mode: " + next);
            if ("kid".equals(next)) startGate();
            else startService(new Intent(this, GateService.class).setAction(GateService.ACTION_STOP));
        }));
        root.addView(toggle);

        Button setPin = new Button(this);
        setPin.setText("Set parent PIN");
        setPin.setOnClickListener(v -> askNewPin());
        root.addView(setPin);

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
        if ("kid".equals(prefs.getString("mode", "adult"))) startGate();
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs.getBoolean(GateService.PENDING, false)) openQuiz();
    }

    @Override public void onBackPressed() {
        Toast.makeText(this, "Switch mode with parent PIN", Toast.LENGTH_SHORT).show();
    }

    private void startGate() {
        Intent gi = new Intent(this, GateService.class).setAction(GateService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(gi); else startService(gi);
    }

    private void openQuiz() {
        Intent qi = new Intent(this, QuizActivity.class);
        qi.putExtra("minutes", prefs.getInt("minutes", 5));
        qi.putExtra("grade", prefs.getInt("grade", 3));
        qi.putExtra("subject", prefs.getString("subject", "math"));
        qi.putExtra("mode", 3);
        startActivity(qi);
    }

    private void askPin(String title, final Runnable onMatch) {
        EditText pin = new EditText(this);
        pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this).setTitle(title).setView(pin)
            .setPositiveButton("OK", (d, w) -> {
                if (prefs.getString("pin", "1234").equals(pin.getText().toString())) onMatch.run();
                else Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void askNewPin() {
        askPin("Current PIN", () -> {
            EditText pin = new EditText(this);
            pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            new AlertDialog.Builder(this).setTitle("New PIN").setView(pin)
                .setPositiveButton("Save", (d, w) -> {
                    String value = pin.getText().toString();
                    if (value.length() < 4) { Toast.makeText(this, "Use at least 4 digits", Toast.LENGTH_SHORT).show(); return; }
                    prefs.edit().putString("pin", value).apply();
                    Toast.makeText(this, "PIN updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null).show();
        });
    }
}
