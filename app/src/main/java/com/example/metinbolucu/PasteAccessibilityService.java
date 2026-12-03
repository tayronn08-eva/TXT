package com.example.metinbolucu;

import android.accessibilityservice.AccessibilityService;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.List;

/**
 * Odaklanmis yazi alanina metni dogrudan yazar. Panoya dokunmaz;
 * sadece dogrudan yazma basarisiz olursa pano + yapistir yoluna duser.
 */
public class PasteAccessibilityService extends AccessibilityService {

    public static volatile PasteAccessibilityService instance;
    private AccessibilityNodeInfo lastFocused;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        AccessibilityNodeInfo src = event.getSource();
        if (src != null && src.isEditable()) {
            lastFocused = src;
        }
    }

    @Override
    public void onInterrupt() {}

    public static boolean isEnabled() {
        return instance != null;
    }

    private AccessibilityNodeInfo findInput() {
        try {
            List<AccessibilityWindowInfo> ws = getWindows();
            if (ws != null) {
                for (AccessibilityWindowInfo w : ws) {
                    if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
                    AccessibilityNodeInfo root = w.getRoot();
                    if (root == null) continue;
                    AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                    if (f != null && f.isEditable()) return f;
                }
            }
        } catch (Exception ignored) {}
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (f != null && f.isEditable()) return f;
        }
        if (lastFocused != null && lastFocused.refresh() && lastFocused.isEditable()) {
            return lastFocused;
        }
        return null;
    }

    /**
     * @return 0 = dogrudan yazildi, 1 = pano ile yapistirildi, -1 = yazi alani bulunamadi/basarisiz
     */
    public int pasteText(String text) {
        AccessibilityNodeInfo node = findInput();
        if (node == null) return -1;

        // 1) Panoya dokunmadan dogrudan yaz
        CharSequence cur = node.getText();
        if (cur == null || node.isShowingHintText()) cur = "";
        int len = cur.length();
        int s = node.getTextSelectionStart();
        int e = node.getTextSelectionEnd();
        if (s < 0 || e < 0 || s > len || e > len) { s = len; e = len; }
        int a = Math.min(s, e), b = Math.max(s, e);
        String merged = cur.subSequence(0, a).toString() + text + cur.subSequence(b, len).toString();

        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, merged);
        if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            Bundle sel = new Bundle();
            int pos = a + text.length();
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, pos);
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, pos);
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel);
            return 0;
        }

        // 2) Yedek: panoya koyup yapistir
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("metin", text));
        if (node.performAction(AccessibilityNodeInfo.ACTION_PASTE)) return 1;
        return -1;
    }
}
