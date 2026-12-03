package com.example.metinbolucu;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_FILE = 1;
    private LinearLayout listBox;
    private TextView status;
    private Button bubbleBtn;
    private Button a11yBtn;
    private boolean bubbleOn = false;

    private int dp(int v) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        return Math.round(v * m.density);
    }

    private Button btn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(16));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("Metin Bölücü");
        title.setTextSize(24);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("1) Üstte gösterme iznini ver\n"
                + "2) Yapıştırma erişimini aç (Erişilebilirlik)\n"
                + "3) .txt dosyalarını ekle\n"
                + "4) Baloncuğu başlat, yazı yazacağın yere dokun, ✂ simgesine bas,\n"
                + "    dosyanın yanındaki \"Yapıştır\" düğmesine dokun.");
        info.setPadding(0, dp(8), 0, dp(12));
        root.addView(info);

        Button perm = btn("Üstte gösterme izni ver");
        perm.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        root.addView(perm);

        a11yBtn = btn("Yapıştırma erişimini aç");
        a11yBtn.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(a11yBtn);

        Button add = btn(".txt dosyası ekle");
        add.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/*");
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(i, REQ_FILE);
        });
        root.addView(add);

        TextView limLabel = new TextView(this);
        limLabel.setText("Parça boyutu (karakter):");
        limLabel.setPadding(0, dp(12), 0, 0);
        root.addView(limLabel);

        EditText lim = new EditText(this);
        lim.setInputType(InputType.TYPE_CLASS_NUMBER);
        lim.setText(String.valueOf(Store.getLimit(this)));
        lim.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) {
                try {
                    Store.setLimit(MainActivity.this, Integer.parseInt(e.toString().trim()));
                } catch (Exception ignored) {}
            }
        });
        root.addView(lim);

        bubbleBtn = btn("Baloncuğu başlat");
        bubbleBtn.setOnClickListener(v -> toggleBubble());
        root.addView(bubbleBtn);

        status = new TextView(this);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);

        TextView lbl = new TextView(this);
        lbl.setText("Kayıtlı dosyalar:");
        lbl.setTextSize(18);
        root.addView(lbl);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);

        setContentView(sv);
        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        a11yBtn.setText(PasteAccessibilityService.isEnabled()
                ? "Yapıştırma erişimi: AÇIK ✓" : "Yapıştırma erişimini aç");
    }

    private void toggleBubble() {
        if (!bubbleOn) {
            if (!Settings.canDrawOverlays(this)) {
                status.setText("Önce üstte gösterme iznini ver.");
                return;
            }
            Intent i = new Intent(this, OverlayService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            bubbleOn = true;
            bubbleBtn.setText("Baloncuğu durdur");
            status.setText("Baloncuk başladı. Oyuna geçebilirsin.");
        } else {
            stopService(new Intent(this, OverlayService.class));
            bubbleOn = false;
            bubbleBtn.setText("Baloncuğu başlat");
            status.setText("Baloncuk durdu.");
        }
    }

    private void refreshList() {
        listBox.removeAllViews();
        List<String> names = Store.list(this);
        if (names.isEmpty()) {
            TextView t = new TextView(this);
            t.setText("Henüz dosya yok.");
            listBox.addView(t);
            return;
        }
        for (String n : names) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            String txt = Store.read(this, n);
            int chars = txt == null ? 0 : txt.length();
            TextView t = new TextView(this);
            t.setText(n + " (" + chars + " karakter)");
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button del = new Button(this);
            del.setText("Sil");
            del.setAllCaps(false);
            del.setOnClickListener(v -> { Store.delete(this, n); refreshList(); });
            row.addView(del);
            listBox.addView(row);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_FILE || res != RESULT_OK || data == null) return;
        try {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    Store.importFile(this, data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                Store.importFile(this, data.getData());
            }
            status.setText("Dosya eklendi.");
        } catch (Exception e) {
            status.setText("Dosya eklenemedi: " + e.getMessage());
        }
        refreshList();
    }
  }
                               
