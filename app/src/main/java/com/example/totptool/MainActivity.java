package com.example.totptool;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private JSONArray accounts = new JSONArray();
    private LinearLayout list;
    private TextView timer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            render();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        Button add = new Button(this);
        add.setText("+ Add account");
        add.setOnClickListener(v -> showAdd());
        Button floating = new Button(this);
        floating.setText("Start floating tool");
        floating.setOnClickListener(v -> startFloating());
        Button stopFloating = new Button(this);
        stopFloating.setText("Stop floating tool");
        stopFloating.setOnClickListener(v -> stopService(new Intent(this, FloatingService.class)));
        EditText pass = new EditText(this);
        pass.setHint("Password");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        try { pass.setText(Store.get(this, "password", "")); }
        catch (Exception e) { toast("Could not read saved password"); }
        Button savePass = new Button(this);
        savePass.setText("Save password");
        savePass.setOnClickListener(v -> {
            try { Store.put(this, "password", pass.getText().toString()); toast("Saved"); }
            catch (Exception e) { toast("Save failed"); }
        });
        Button access = new Button(this);
        access.setText("Enable PASS auto paste");
        access.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        timer = new TextView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(add);
        root.addView(floating);
        root.addView(stopFloating);
        root.addView(pass);
        root.addView(savePass);
        root.addView(access);
        root.addView(timer);
        root.addView(list);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(root);
        setContentView(scroll);
        try {
            accounts = new JSONArray(Store.load(this));
        } catch (Exception e) {
            add.setEnabled(false); // do not overwrite data we could not read
            toast("Could not read saved accounts");
        }
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    private void startFloating() {
        if (!Settings.canDrawOverlays(this)) {
            toast("Allow 'Display over other apps', then tap again");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        startForegroundService(new Intent(this, FloatingService.class));
    }

    private void render() {
        long now = System.currentTimeMillis() / 1000;
        timer.setText("New code in " + (30 - now % 30) + "s  (tap = copy, hold = delete)");
        list.removeAllViews();
        for (int i = 0; i < accounts.length(); i++) {
            final int index = i;
            JSONObject a = accounts.optJSONObject(i);
            String code = Totp.code(Totp.decode(a.optString("secret")), now, 6);
            TextView row = new TextView(this);
            row.setTextSize(28);
            row.setPadding(0, 24, 0, 24);
            row.setText(a.optString("name") + "\n" + code);
            row.setOnClickListener(v -> {
                getSystemService(ClipboardManager.class)
                        .setPrimaryClip(ClipData.newPlainText("code", code));
                toast("Copied");
            });
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setMessage("Delete this account?")
                        .setPositiveButton("Delete", (d, w) -> { accounts.remove(index); persist(); })
                        .setNegativeButton("Cancel", null).show();
                return true;
            });
            list.addView(row);
        }
    }

    private void showAdd() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText name = new EditText(this);
        name.setHint("Account name");
        EditText secret = new EditText(this);
        secret.setHint("Base32 secret or otpauth:// link");
        Button gen = new Button(this);
        gen.setText("Generate new secret");
        gen.setOnClickListener(v -> secret.setText(Totp.randomSecret()));
        box.addView(name);
        box.addView(secret);
        box.addView(gen);
        new AlertDialog.Builder(this).setTitle("Add account").setView(box)
                .setPositiveButton("Save", (d, w) ->
                        add(name.getText().toString().trim(), secret.getText().toString().trim()))
                .setNegativeButton("Cancel", null).show();
    }

    private void add(String name, String secret) {
        try {
            if (secret.startsWith("otpauth://")) {
                Uri u = Uri.parse(secret);
                String alg = u.getQueryParameter("algorithm");
                String digits = u.getQueryParameter("digits");
                String period = u.getQueryParameter("period");
                if (!"totp".equals(u.getHost())
                        || (alg != null && !alg.equalsIgnoreCase("SHA1"))
                        || (digits != null && !digits.equals("6"))
                        || (period != null && !period.equals("30"))) {
                    toast("Only TOTP SHA1, 6 digits, 30s is supported");
                    return;
                }
                if (name.isEmpty() && u.getPath() != null) name = u.getPath().replaceFirst("^/", "");
                secret = u.getQueryParameter("secret");
            }
            Totp.decode(secret); // validate
            accounts.put(new JSONObject().put("name", name.isEmpty() ? "Account" : name).put("secret", secret));
            persist();
        } catch (Exception e) {
            toast("Invalid secret");
        }
    }

    private void persist() {
        try { Store.save(this, accounts.toString()); }
        catch (Exception e) { toast("Save failed"); }
        render();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
