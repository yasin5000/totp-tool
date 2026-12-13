package com.example.totptool;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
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

    private ValueAnimator background;
    private ProgressBar progress;
    private TextView poolLeft, recoveryView;

    private void showRecovery() {
        String m = Names.recovery(this);
        recoveryView.setText(m.isEmpty() ? "(none yet)" : m);
    }

    private void showPool() {
        int n = Store.poolCount(this);
        poolLeft.setText(n < 0 ? "Could not read pool" : "Passwords left: " + n);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 16);
        root.setPadding(pad, pad, pad, pad);

        TextView title = Ui.text(this, "TOTP TOOL PRO", 28, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.08f);
        title.setShadowLayer(24, 0, 0, Ui.CYAN);
        root.addView(title);
        root.addView(Ui.text(this, "Codes  \u2022  Password  \u2022  Sheet sender", 13, Ui.MUTED));

        LinearLayout floatCard = section(root, "Floating tool", 0);
        Ui.add(floatCard, Ui.button(this, "Start floating tool", this::startFloating));
        Ui.add(floatCard, Ui.button(this, "Stop floating tool",
                () -> stopService(new Intent(this, FloatingService.class))));

        LinearLayout toggleCard = section(root, "Floating buttons on/off", 1);
        for (String[] t : FloatingService.TOGGLES) {
            Switch sw = new Switch(this);
            sw.setText(t[1]);
            sw.setTextColor(Color.WHITE);
            sw.setChecked(getSharedPreferences("floatbtn", 0).getBoolean(t[0], true));
            sw.setOnCheckedChangeListener((v, on) ->
                    getSharedPreferences("floatbtn", 0).edit().putBoolean(t[0], on).apply());
            Ui.add(toggleCard, sw);
        }

        LinearLayout nameCard = section(root, "Name generator", 2);
        Spinner country = new Spinner(this);
        country.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Names.COUNTRIES));
        country.setSelection(Math.max(0, java.util.Arrays.asList(Names.COUNTRIES).indexOf(Names.country(this))));
        Spinner gender = new Spinner(this);
        gender.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Names.GENDERS));
        gender.setSelection(Math.max(0, java.util.Arrays.asList(Names.GENDERS).indexOf(Names.gender(this))));
        Ui.add(nameCard, Ui.text(this, "Country", 13, Ui.MUTED));
        nameCard.addView(country);
        Ui.add(nameCard, Ui.text(this, "Gender", 13, Ui.MUTED));
        nameCard.addView(gender);
        TextView nameView = Ui.text(this, "", 20, Color.WHITE);
        nameView.setTypeface(Typeface.DEFAULT_BOLD);
        Ui.add(nameCard, nameView);
        TextView used = Ui.text(this, "Used names: " + Names.usedCount(this) + "   Used Gmails: " + Names.usedMailCount(this), 13, Ui.MUTED);
        Runnable save = () -> Names.choose(this, (String) country.getSelectedItem(), (String) gender.getSelectedItem());
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, android.view.View v, int i, long id) { save.run(); }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        };
        country.setOnItemSelectedListener(listener);
        gender.setOnItemSelectedListener(listener);
        Ui.add(nameCard, Ui.button(this, "Generate name (auto copy)", () -> {
            save.run();
            String n = Names.next(this);
            if (n == null) { toast("All names used. Reset used names"); return; }
            nameView.setText(n);
            used.setText("Used names: " + Names.usedCount(this) + "   Used Gmails: " + Names.usedMailCount(this));
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("name", n));
            toast("Copied");
        }));
        Ui.add(nameCard, Ui.button(this, "Generate Gmail (auto copy)", () -> {
            save.run();
            String m = Names.gmail(this);
            if (m == null) { toast("Could not make a new address"); return; }
            nameView.setText(m);
            used.setText("Used names: " + Names.usedCount(this) + "   Used Gmails: " + Names.usedMailCount(this));
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("gmail", m));
            toast("Copied");
        }));
        Ui.add(nameCard, Ui.button(this, "Reset used names", () -> {
            Names.resetUsed(this);
            Names.resetMail(this);
            used.setText("Used names: 0   Used Gmails: 0");
            toast("Reset");
        }));
        Ui.add(nameCard, used);
        Ui.add(nameCard, Ui.text(this, "Recovery mail (last mail saved to the sheet)", 13, Ui.MUTED));
        recoveryView = Ui.text(this, "", 16, Color.WHITE);
        Ui.add(nameCard, recoveryView);
        Ui.add(nameCard, Ui.button(this, "Copy recovery mail", () -> {
            String m = Names.recovery(this);
            if (m.isEmpty()) { toast("No recovery mail yet"); return; }
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("recovery", m));
            toast("Copied");
        }));
        showRecovery();

        LinearLayout sheetCard = section(root, "Google Sheet", 3);
        EditText link = Ui.input(this, "Paste Apps Script link (.../exec)");
        link.setText(Sheet.url(this));
        Ui.add(sheetCard, link);
        Ui.add(sheetCard, Ui.button(this, "Save sheet link", () -> {
            String u = link.getText().toString().trim();
            if (!Sheet.validUrl(u)) { toast("Use the script.google.com link ending in /exec"); return; }
            getSharedPreferences("sheet", 0).edit().putString("url", u).apply();
            toast("Saved");
        }));
        TextView count = Ui.text(this, "", 15, Color.WHITE);
        Ui.add(sheetCard, count);
        showCount(count);
        LinearLayout change = new LinearLayout(this);
        change.addView(Ui.button(this, "- Remove SEND", () -> setButtons(count, -1)),
                new LinearLayout.LayoutParams(0, -2, 1));
        change.addView(Ui.button(this, "+ Add SEND", () -> setButtons(count, 1)),
                new LinearLayout.LayoutParams(0, -2, 1));
        Ui.add(sheetCard, change);

        LinearLayout passCard = section(root, "Password", 4);
        EditText pass = Ui.input(this, "Password");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        try { pass.setText(Store.get(this, "password", "")); }
        catch (Exception e) { toast("Could not read saved password"); }
        Ui.add(passCard, pass);
        Ui.add(passCard, Ui.button(this, "Save password", () -> {
            try { Store.put(this, "password", pass.getText().toString()); toast("Saved"); }
            catch (Exception e) { toast("Save failed"); }
        }));
        Ui.add(passCard, Ui.button(this, "Enable PASS auto paste",
                () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));

        LinearLayout poolCard = section(root, "Password pool", 5);
        EditText pool = Ui.input(this, "Passwords, one per line");
        pool.setSingleLine(false);
        pool.setMinLines(3);
        pool.setGravity(android.view.Gravity.TOP);
        Ui.add(poolCard, pool);
        poolLeft = Ui.text(this, "", 15, Color.WHITE);
        Ui.add(poolCard, Ui.button(this, "Add to pool", () -> {
            try {
                Store.poolAdd(this, pool.getText().toString());
                pool.setText("");
                showPool();
                toast("Added");
            } catch (Exception e) { toast("Save failed"); }
        }));
        Ui.add(poolCard, Ui.button(this, "Clear pool", () ->
                new AlertDialog.Builder(this).setMessage("Delete all passwords in the pool?")
                        .setPositiveButton("Delete", (d, w) -> {
                            try { Store.poolClear(this); showPool(); }
                            catch (Exception e) { toast("Failed"); }
                        }).setNegativeButton("Cancel", null).show()));
        Ui.add(poolCard, poolLeft);
        showPool();

        LinearLayout codeCard = section(root, "Authenticator", 6);
        Button add = Ui.button(this, "+ Add account", this::showAdd);
        Ui.add(codeCard, add);
        timer = Ui.text(this, "", 13, Ui.MUTED);
        Ui.add(codeCard, timer);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(30000);
        progress.setProgressTintList(ColorStateList.valueOf(Ui.CYAN));
        Ui.add(codeCard, progress);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        Ui.add(codeCard, list);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setFillViewport(true);
        scroll.addView(root);
        background = Ui.aurora(scroll);
        setContentView(scroll);
        try {
            accounts = new JSONArray(Store.load(this));
        } catch (Exception e) {
            add.setEnabled(false); // do not overwrite data we could not read
            toast("Could not read saved accounts");
        }
    }

    private LinearLayout section(LinearLayout root, String name, int order) {
        LinearLayout card = Ui.card(this);
        TextView t = Ui.text(this, name, 18, Ui.CYAN);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(t);
        Ui.add(root, card);
        Ui.enter(card, order);
        return card;
    }

    private void showCount(TextView t) {
        int n = Sheet.buttons(this);
        t.setText("SEND buttons: " + n + "  (columns A to " + Sheet.letter(n) + ")");
    }

    private void setButtons(TextView t, int change) {
        int n = Math.max(1, Math.min(10, Sheet.buttons(this) + change));
        getSharedPreferences("sheet", 0).edit().putInt("buttons", n).apply();
        showCount(t);
        toast("Restart the floating tool to apply");
    }

    @Override protected void onResume() { super.onResume(); showPool(); showRecovery(); background.start(); handler.post(tick); }
    @Override protected void onPause() {
        super.onPause();
        background.cancel();
        handler.removeCallbacks(tick);
    }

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
        progress.setProgress((int) (30000 - System.currentTimeMillis() % 30000), true);
        timer.setText("New code in " + (30 - now % 30) + "s  (tap = copy, hold = delete)");
        list.removeAllViews();
        for (int i = 0; i < accounts.length(); i++) {
            final int index = i;
            JSONObject a = accounts.optJSONObject(i);
            String code = Totp.code(Totp.decode(a.optString("secret")), now, 6);
            TextView row = Ui.text(this, "", 26, Color.WHITE);
            row.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            row.setBackground(Ui.shape(this, 16, 0xFF0C1228, 0xFF17204A));
            row.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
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
            Ui.add(list, row);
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
