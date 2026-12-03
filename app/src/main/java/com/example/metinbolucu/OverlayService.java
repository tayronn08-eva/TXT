package com.example.metinbolucu;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class OverlayService extends Service {

    private static final String CH = "bubble";

    private WindowManager wm;
    private TextView bubble;
    private WindowManager.LayoutParams bp;
    private LinearLayout panel;
    private boolean panelOn = false;

    private String curName;
    private List<String> parts;
    private int idx;

    private float density;
    private int screenW, screenH;

    @Override
    public IBinder onBind(Intent i) { return null; }

    private int dp(int v) { return Math.round(v * density); }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Baloncuk",
                NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, CH)
                .setContentTitle("Metin Bölücü çalışıyor")
                .setSmallIcon(android.R.drawable.ic_menu_edit)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }

        if (bubble == null) {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            DisplayMetrics m = getResources().getDisplayMetrics();
            density = m.density; screenW = m.widthPixels; screenH = m.heightPixels;
            makeBubble();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        removePanel();
        if (bubble != null) { try { wm.removeView(bubble); } catch (Exception ignored) {} bubble = null; }
        super.onDestroy();
    }

    private WindowManager.LayoutParams lp(int w, int h) {
        return new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                // NOT_FOCUSABLE: yazi alani odagini kaybetmez, yapistirma buraya yapilir
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
    }

    private void makeBubble() {
        bubble = new TextView(this);
        bubble.setText("✂");
        bubble.setTextSize(22);
        bubble.setTextColor(0xFFFFFFFF);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xCC1E88E5);
        g.setStroke(dp(2), 0xFFFFFFFF);
        bubble.setBackground(g);

        bp = lp(dp(52), dp(52));
        bp.gravity = Gravity.TOP | Gravity.START;
        bp.x = dp(8);
        bp.y = screenH / 3;

        final float[] down = new float[4];
        final boolean[] moved = {false};
        bubble.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX(); down[1] = e.getRawY();
                    down[2] = bp.x; down[3] = bp.y;
                    moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - down[0], dy = e.getRawY() - down[1];
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved[0] = true;
                    if (moved[0]) {
                        bp.x = (int) (down[2] + dx);
                        bp.y = (int) (down[3] + dy);
                        wm.updateViewLayout(bubble, bp);
                        if (panelOn) { removePanel(); }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved[0]) toggle();
                    return true;
            }
            return false;
        });
        wm.addView(bubble, bp);
    }

    private void toggle() {
        if (panelOn) removePanel(); else showPanel();
    }

    private void removePanel() {
        if (panel != null) { try { wm.removeView(panel); } catch (Exception ignored) {} panel = null; }
        panelOn = false;
    }

    private void showPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xF2FFFFFF);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), 0xFF888888);
        panel.setBackground(g);

        int w = Math.min(dp(300), screenW - dp(16));
        WindowManager.LayoutParams pp = lp(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.gravity = Gravity.TOP | Gravity.START;
        pp.x = Math.max(dp(8), Math.min(bp.x + dp(58), screenW - w - dp(8)));
        pp.y = Math.max(dp(8), Math.min(bp.y, screenH - dp(420)));
        wm.addView(panel, pp);
        panelOn = true;

        if (curName == null) fillList(); else fillPart();
    }

    private TextView label(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xFF111111);
        return t;
    }

    private Button small(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        return b;
    }

    private LinearLayout headerRow(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = label(title, 16);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button x = small("✕");
        x.setOnClickListener(v -> removePanel());
        row.addView(x);
        return row;
    }

    /** Dosya listesi: ismine dokun = parcalara bol, "Yapıştır" = tamamini yazi alanina yaz */
    private void fillList() {
        panel.removeAllViews();
        panel.addView(headerRow("Dosyalar"));

        TextView st = label("", 13);

        List<String> names = Store.list(this);
        if (names.isEmpty()) {
            panel.addView(label("Dosya yok. Uygulamayı açıp .txt ekle.", 14));
            return;
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        sv.addView(box);
        for (String n : names) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            Button open = small(n);
            open.setOnClickListener(v -> openFile(n));
            row.addView(open, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button paste = small("Yapıştır");
            paste.setOnClickListener(v -> {
                String txt = Store.read(this, n);
                if (txt == null) { st.setText("Dosya okunamadı."); return; }
                st.setText(doPaste(txt, n));
            });
            row.addView(paste);
            box.addView(row);
        }
        panel.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.min(dp(260), screenH / 2)));
        panel.addView(st);
    }

    private void openFile(String name) {
        String txt = Store.read(this, name);
        if (txt == null) { curName = null; return; }
        curName = name;
        parts = Store.split(txt, Store.getLimit(this));
        idx = Math.min(Store.getIdx(this, name), Math.max(0, parts.size() - 1));
        fillPart();
    }

    /** Parca gorunumu: ◀ ▶ Başa, Kopyala, Yapıştır */
    private void fillPart() {
        panel.removeAllViews();
        panel.addView(headerRow(curName));

        if (parts == null || parts.isEmpty()) {
            panel.addView(label("Dosya boş.", 14));
            Button back = small("Dosyalar");
            back.setOnClickListener(v -> { curName = null; fillList(); });
            panel.addView(back);
            return;
        }

        boolean done = idx >= parts.size();
        String cur = done ? "" : parts.get(idx);

        panel.addView(label(done
                ? "Hepsi bitti (" + parts.size() + " parça)"
                : "Parça " + (idx + 1) + " / " + parts.size() + " (" + cur.length() + " karakter)", 14));

        TextView st = label(done ? "Bitti. 'Başa' ile yeniden başla." : "", 13);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        Button prev = small("◀");
        prev.setOnClickListener(v -> { idx = Math.max(0, idx - 1); Store.setIdx(this, curName, idx); fillPart(); });
        Button next = small("▶");
        next.setOnClickListener(v -> { idx = Math.min(parts.size(), idx + 1); Store.setIdx(this, curName, idx); fillPart(); });
        Button head = small("Başa");
        head.setOnClickListener(v -> { idx = 0; Store.setIdx(this, curName, idx); fillPart(); });
        Button files = small("Dosyalar");
        files.setOnClickListener(v -> { curName = null; fillList(); });
        nav.addView(prev); nav.addView(next); nav.addView(head); nav.addView(files);
        panel.addView(nav);

        if (!done) {
            LinearLayout act = new LinearLayout(this);
            act.setOrientation(LinearLayout.HORIZONTAL);

            Button copy = small("Kopyala");
            copy.setOnClickListener(v -> {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("parca", cur));
                    idx++;
                    Store.setIdx(this, curName, idx);
                    fillPart();
                    toastLike("Parça " + idx + " kopyalandı. Sohbete yapıştır.");
                } catch (Exception e) {
                    st.setText("Kopyalanamadı. Parça boyutunu küçült.");
                }
            });
            Button paste = small("Yapıştır");
            paste.setOnClickListener(v -> {
                String msg = doPaste(cur, "Parça " + (idx + 1));
                if (msg.startsWith("✓")) {
                    idx++;
                    Store.setIdx(this, curName, idx);
                    fillPart();
                    toastLike(msg);
                } else {
                    st.setText(msg);
                }
            });
            act.addView(copy); act.addView(paste);
            panel.addView(act);
            panel.addView(label("Sıradaki: parça " + (idx + 1), 12));
        }
        panel.addView(st);
    }

    private void toastLike(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Metni odaklı yazı alanına yazar. Basarili ise "✓" ile baslayan mesaj doner. */
    private String doPaste(String text, String what) {
        PasteAccessibilityService s = PasteAccessibilityService.instance;
        if (s == null) {
            return "Yapıştırma erişimi kapalı. Uygulamayı açıp 'Yapıştırma erişimini aç' de.";
        }
        int r = s.pasteText(text);
        if (r == 0) return "✓ " + what + " yazıldı.";
        if (r == 1) return "✓ " + what + " yapıştırıldı (pano kullanıldı).";
        return "Yazı alanı bulunamadı. Önce yazacağın yere dokun, sonra ✂ simgesine bas.";
    }
          }
                                
