package com.example.totptool;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.widget.*;

public class FloatingService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout root, panel;
    private Button bubble, passButton, icon;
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
        panel.setBackgroundColor(Color.rgb(30, 30, 30));
        panel.setPadding(24, 24, 24, 24);
        panel.setVisibility(View.GONE);

        input = new EditText(this);
        input.setHint("Paste secret key");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setSingleLine(true);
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
        root.addView(bubble);
        root.addView(passButton);
        root.addView(panel);
        wm.addView(root, params);
        handler.post(tick);
    }

    private void hide() {
        expand(false);
        bubble.setVisibility(View.GONE);
        passButton.setVisibility(View.GONE);
        icon.setVisibility(View.VISIBLE);
    }

    private void expand(boolean open) {
        icon.setVisibility(View.GONE);
        bubble.setVisibility(open ? View.GONE : View.VISIBLE);
        panel.setVisibility(open ? View.VISIBLE : View.GONE);
        passButton.setVisibility(open ? View.GONE : View.VISIBLE);
        // focusable only while open, so the keyboard and clipboard work
        if (open) params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        else params.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        params.flags = open ? params.flags | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL : params.flags;
        wm.updateViewLayout(root, params);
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
                    x = e.getRawX(); y = e.getRawY(); px = params.x; py = params.y; moved = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int) (e.getRawX() - x), dy = (int) (e.getRawY() - y);
                    if (Math.abs(dx) > 15 || Math.abs(dy) > 15) moved = true;
                    if (moved) { params.x = px + dx; params.y = py + dy; wm.updateViewLayout(root, params); }
                } else if (e.getAction() == MotionEvent.ACTION_UP && !moved) {
                    view.performClick();
                }
                return true;
            }
        });
    }

    private Button button(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(v -> r.run());
        return b;
    }
    private TextView text(int size) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }
    private LinearLayout row(View... views) {
        LinearLayout l = new LinearLayout(this);
        for (View v : views) l.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }
}
