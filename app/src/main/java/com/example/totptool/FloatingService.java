package com.example.totptool;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;

public class FloatingService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout root, panel, sends;
    private boolean sending;
    private Button bubble, passButton, genButton, nameButton, pasteButton, copyPassButton, pastePassButton, mailButton, pasteMailButton, recoveryButton, icon, yesButton, noButton;
    private LinearLayout pendingBox, grid;
    private TextView pendingText;
    private String pendingMail;
    private boolean choosing;
    private EditText input;
    private TextView codeView, timerView;
    private byte[] key;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            handler.postDelayed(this, 500);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "stop".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("float", "Floating tool",
                NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, FloatingService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "float")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("TOTP floating tool is on")
                .setContentText("Tap to turn off")
                .setContentIntent(stop).build();
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        if (root == null) show();
        return START_NOT_STICKY;
    }

    private void show() {
        wm = getSystemService(WindowManager.class);
        params = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.y = 300;

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        bubble = button("CODE", () -> expand(true));
        drag(bubble);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.shape(this, 22, 0xF20B1024, 0xF2241452));
        panel.setPadding(24, 24, 24, 24);
        panel.setVisibility(View.GONE);

        input = Ui.input(this, "Paste secret key");
        codeView = text(34);
        timerView = text(16);

        panel.addView(input, new LinearLayout.LayoutParams(
                (int) (280 * getResources().getDisplayMetrics().density), -2));
        panel.addView(row(button("Paste", this::paste), button("Generate", this::generate)));
        panel.addView(codeView);
        panel.addView(timerView);
        panel.addView(row(button("Copy", this::copy), button("Replace", this::replace),
                button("Close", () -> expand(false))));
        passButton = button("PASS", this::fillPassword);
        genButton = button("OTP", this::quickGenerate);
        nameButton = button("NAME", this::generateName);
        pasteButton = button("PASTE", this::pasteClipboard);
        mailButton = button("GMAIL", this::generateGmail);
        pasteMailButton = button("PASTE MAIL", this::pasteGmail);
        recoveryButton = button("RECOVERY", this::copyRecovery);
        copyPassButton = button("COPY PASS", this::copyPoolPassword);
        pastePassButton = button("PASTE PASS", this::pastePoolPassword);
        icon = button("\uD83D\uDD11", () -> expand(false));
        icon.setVisibility(View.GONE);
        drag(icon);
        // a touch anywhere outside the floating tool shrinks it to the icon
        root.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_OUTSIDE) hide();
            return false;
        });
        root.addView(icon, new LinearLayout.LayoutParams(
                (int) (56 * getResources().getDisplayMetrics().density), -2));
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        root.addView(grid);
        root.addView(panel);
        sends = new LinearLayout(this);
        sends.setOrientation(LinearLayout.VERTICAL);
        buildSends(false);
        pendingBox = new LinearLayout(this);
        pendingBox.setOrientation(LinearLayout.VERTICAL);
        pendingBox.setBackground(Ui.shape(this, 16, 0xF20B1024, 0xF2241452));
        pendingBox.setPadding(16, 16, 16, 16);
        pendingText = text(13);
        yesButton = button("Yes", this::pendingYes);
        noButton = button("No", this::pendingNo);
        pendingBox.addView(pendingText);
        pendingBox.addView(row(yesButton, noButton));
        pendingBox.setVisibility(View.GONE);
        root.addView(pendingBox);
        wm.addView(root, params);
        setCollapsed(true);
        getSharedPreferences("floatbtn", 0).registerOnSharedPreferenceChangeListener(toggleListener);
        handler.post(tick);
    }

    static final String[][] TOGGLES = {
        {"code", "CODE (code panel)"}, {"generate", "NAME (generate + copy)"},
        {"gmail", "GMAIL (generate + copy)"}, {"pastegmail", "PASTE MAIL"},
        {"paste", "PASTE"}, {"recovery", "RECOVERY (copy)"},
        {"copypass", "COPY PASS"}, {"pastepass", "PASTE PASS"},
        {"pass", "PASS (saved password)"}, {"otp", "OTP"}, {"send", "SEND buttons"}};

    private boolean on(String key) { return getSharedPreferences("floatbtn", 0).getBoolean(key, true); }

    // Shows the collapsed buttons that are switched on in the app, two per row.
    // With none on, a small key stays.
    private void setCollapsed(boolean show) {
        View[] views = {bubble, nameButton, mailButton, pasteMailButton, pasteButton, recoveryButton,
                copyPassButton, pastePassButton, passButton, genButton, sends};
        for (View v : views) {
            if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
        }
        grid.removeAllViews();
        boolean any = false;
        int n = 0;
        LinearLayout line = null;
        for (int i = 0; i < views.length - 1; i++) {
            if (!show || !on(TOGGLES[i][0])) continue;
            if (n % 2 == 0) { line = new LinearLayout(this); grid.addView(line); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(2, 2, 2, 2);
            line.addView(views[i], lp);
            views[i].setVisibility(View.VISIBLE);
            n++;
            any = true;
        }
        boolean showSends = show && (on("send") || choosing);
        grid.addView(sends);
        sends.setVisibility(showSends ? View.VISIBLE : View.GONE);
        any |= showSends;
        if (pendingBox != null) pendingBox.setVisibility(show && pendingMail != null ? View.VISIBLE : View.GONE);
        if (show && !any) icon.setVisibility(View.VISIBLE);
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener toggleListener = (p, k) -> {
        if (root != null && panel.getVisibility() != View.VISIBLE && icon.getVisibility() != View.VISIBLE) {
            icon.setVisibility(View.GONE);
            setCollapsed(true);
        }
    };

    private void hide() {
        expand(false);
        setCollapsed(false);
        icon.setVisibility(View.VISIBLE);
        Ui.enter(icon, 0);
    }

    private void expand(boolean open) {
        icon.setVisibility(View.GONE);
        panel.setVisibility(open ? View.VISIBLE : View.GONE);
        setCollapsed(!open);
        Ui.enter(open ? panel : bubble, 0);
        // focusable only while open, so the keyboard and clipboard work
        if (open) params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        else params.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        params.flags = open ? params.flags | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL : params.flags;
        wm.updateViewLayout(root, params);
    }

    // Android only lets a focused window read the clipboard, so take focus briefly.
    private void readClipboard(java.util.function.Consumer<String> done) {
        if (sending) return;
        sending = true;
        params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        params.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        wm.updateViewLayout(root, params);
        handler.postDelayed(() -> {
            ClipData c = getSystemService(ClipboardManager.class).getPrimaryClip();
            String value = c == null || c.getItemCount() == 0 ? ""
                    : c.getItemAt(0).coerceToText(this).toString().trim();
            params.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            wm.updateViewLayout(root, params);
            sending = false;
            done.accept(value);
        }, 300);
    }

    private void buildSends(boolean highlight) {
        sends.removeAllViews();
        LinearLayout line = null;
        for (int c = 1; c <= Sheet.buttons(this); c++) {
            final int column = c;
            if ((c - 1) % 3 == 0) { line = new LinearLayout(this); sends.addView(line); }
            Button b = button((highlight ? "\u25B6 " : "") + "SEND " + c, () -> sendClipboard(column));
            if (highlight) b.setBackground(Ui.shape(this, 12, Ui.PINK, Ui.VIOLET));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(2, 2, 2, 2);
            line.addView(b, lp);
        }
    }

    private void showPending() {
        yesButton.setVisibility(choosing ? View.GONE : View.VISIBLE);
        noButton.setText(choosing ? "Cancel" : "No");
        pendingText.setText("Pending:\n" + pendingMail + "\n"
                + (choosing ? "Tap the SEND number" : "Send to sheet?"));
        buildSends(choosing);
        setCollapsed(true);
    }

    private void pendingYes() { choosing = true; showPending(); }

    private void pendingNo() {
        pendingMail = null;
        choosing = false;
        buildSends(false);
        setCollapsed(true);
    }

    private void sendClipboard(int column) {
        if (choosing && pendingMail != null) {
            final String mail = pendingMail;
            Sheet.send(this, column, mail, () -> Names.setRecovery(this, mail));
            pendingNo();
            return;
        }
        readClipboard(value -> {
            if (value.isEmpty()) toast("Copy something first");
            else if (value.matches("\\S+@\\S+")) Sheet.send(this, column, value, () -> Names.setRecovery(this, value));
            else Sheet.send(this, column, value);
        });
    }

    // One tap: new unique name for the country and gender picked in the app, copied to the clipboard.
    private void generateName() {
        String n = Names.next(this);
        if (n == null) { toast("All names used. Reset in the app"); return; }
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("name", n));
        toast(n + " copied");
    }

    // Copies the next password from the app's pool, then removes it from the pool.
    private void copyPoolPassword() {
        try {
            String p = Store.poolPeek(this);
            if (p == null) { toast("Password pool is empty"); return; }
            ClipData clip = ClipData.newPlainText("password", p);
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
            clip.getDescription().setExtras(extras);
            getSystemService(ClipboardManager.class).setPrimaryClip(clip);
            Store.poolDrop(this);
            toast("Copied. " + Store.poolCount(this) + " left");
        } catch (Exception e) { toast("Could not read pool"); }
    }

    // Types the next pool password into the focused box, then removes it from the pool.
    private void pastePoolPassword() {
        try {
            String p = Store.poolPeek(this);
            if (p == null) { toast("Password pool is empty"); return; }
            if (!PasteService.fill(p)) {
                toast("Tap a text box first, and enable PASS auto paste in the app");
                return;
            }
            Store.poolDrop(this);
            toast("Pasted. " + Store.poolCount(this) + " left");
        } catch (Exception e) { toast("Could not read pool"); }
    }

    // New unique Gmail address, copied to the clipboard.
    private void generateGmail() {
        String m = Names.gmail(this);
        if (m == null) { toast("Could not make a new address"); return; }
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("gmail", m));
        toast(m + " copied");
        pendingMail = m;
        choosing = false;
        showPending();
    }

    // Copies the last mail that was saved to the sheet.
    private void copyRecovery() {
        String m = Names.recovery(this);
        if (m.isEmpty()) { toast("No recovery mail yet. Send a mail to the sheet first"); return; }
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("recovery", m));
        toast(m + " copied");
    }

    // Types the last generated Gmail address into the focused box.
    private void pasteGmail() {
        String m = Names.lastMail(this);
        if (m.isEmpty()) { toast("Generate a Gmail first"); return; }
        if (!PasteService.fill(m)) {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("gmail", m));
            toast("Copied. Long press the box to paste (or enable PASS auto paste in the app)");
        }
    }

    // Types the copied text into the focused box.
    private void pasteClipboard() {
        readClipboard(value -> {
            if (value.isEmpty()) { toast("Nothing copied"); return; }
            handler.postDelayed(() -> {
                if (!PasteService.fill(value)) toast("Tap a text box first, and enable PASS auto paste in the app");
            }, 200);
        });
    }

    // One tap: copied secret key -> 6 digit code -> copied back to the clipboard.
    private void quickGenerate() {
        readClipboard(value -> {
            if (value.isEmpty()) { toast("Copy the secret key first"); return; }
            try {
                key = Totp.decode(value);
                input.setText(value);
                update();
                String code = Totp.code(key, System.currentTimeMillis() / 1000, 6);
                getSystemService(ClipboardManager.class)
                        .setPrimaryClip(ClipData.newPlainText("code", code));
                toast(code + " copied");
            } catch (IllegalArgumentException e) {
                key = null;
                update();
                toast("Invalid key in clipboard");
            }
        });
    }

    private void fillPassword() {
        try {
            String p = Store.get(this, "password", "");
            if (p.isEmpty()) { toast("Save a password in the app first"); return; }
            if (PasteService.fill(p)) return;
            ClipData clip = ClipData.newPlainText("password", p);
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
            clip.getDescription().setExtras(extras);
            getSystemService(ClipboardManager.class).setPrimaryClip(clip);
            toast("Copied. Long press the box to paste");
        } catch (Exception e) {
            toast("Could not read password");
        }
    }

    private void paste() {
        ClipData c = getSystemService(ClipboardManager.class).getPrimaryClip();
        if (c == null || c.getItemCount() == 0) { toast("Clipboard empty (long press the box to paste)"); return; }
        input.setText(c.getItemAt(0).coerceToText(this).toString().trim());
        generate();
    }

    private void generate() {
        try {
            key = Totp.decode(input.getText().toString());
            update();
        } catch (IllegalArgumentException e) {
            key = null;
            update();
            toast("Invalid key");
        }
    }

    private void replace() {
        key = null;
        input.setText("");
        update();
        paste();
    }

    private void copy() {
        if (key == null) return;
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("code",
                Totp.code(key, System.currentTimeMillis() / 1000, 6)));
        toast("Copied");
    }

    private void update() {
        long now = System.currentTimeMillis() / 1000;
        codeView.setText(key == null ? "------" : Totp.code(key, now, 6));
        timerView.setText(key == null ? "" : "New code in " + (30 - now % 30) + "s");
    }

    private void drag(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float x, y; int px, py; boolean moved;
            @Override public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    Ui.press(view, e);
                    x = e.getRawX(); y = e.getRawY(); px = params.x; py = params.y; moved = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - x), dy = (int) (e.getRawY() - y);
                    if (Math.abs(dx) > 15 || Math.abs(dy) > 15) moved = true;
                    if (moved) { params.x = px + dx; params.y = py + dy; wm.updateViewLayout(root, params); }
                } else if (e.getAction() == MotionEvent.ACTION_UP) {
                    Ui.press(view, e);
                    if (!moved) view.performClick();
                }
                return true;
            }
        });
    }

    private Button button(String s, Runnable r) {
        Button b = Ui.button(this, s, r);
        b.setTextSize(11);
        b.setSingleLine(true);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        return b;
    }
    private TextView text(int size) {
        TextView t = Ui.text(this, "", size, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return t;
    }
    private LinearLayout row(View... views) {
        LinearLayout l = new LinearLayout(this);
        for (View v : views) l.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        getSharedPreferences("floatbtn", 0).unregisterOnSharedPreferenceChangeListener(toggleListener);
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }
}
