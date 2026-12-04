package com.milo.app;

import android.accessibilityservice.AccessibilityService;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

/** Taps WhatsApp's send button, only just after Milo has prepared a message. */
public class SendService extends AccessibilityService {
    static long sendUntil;
    static String expected, query;
    static long searchUntil;
    private long lastTap;

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (SystemClock.elapsedRealtime() < searchUntil) search();
        if (SystemClock.elapsedRealtime() > sendUntil) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !"com.whatsapp".contentEquals(String.valueOf(root.getPackageName()))) return;
        // The text box must hold exactly Milo's message
        List<AccessibilityNodeInfo> box = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/entry");
        if (box.isEmpty() || box.get(0).getText() == null
                || !box.get(0).getText().toString().equals(expected)) return;
        List<AccessibilityNodeInfo> send = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/send");
        if (!send.isEmpty() && send.get(0).performAction(AccessibilityNodeInfo.ACTION_CLICK)) sendUntil = 0;
    }
    /** Opens Hotstar's search and types the title. The user picks the result. */
    private void search() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !"in.startv.hotstar".contentEquals(String.valueOf(root.getPackageName()))) return;
        AccessibilityNodeInfo box = find(root, true);
        if (box != null) {
            Bundle b = new Bundle();
            b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query);
            if (box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)) searchUntil = 0;
            return;
        }
        if (SystemClock.elapsedRealtime() - lastTap < 3000) return;
        AccessibilityNodeInfo n = find(root, false);
        while (n != null && !n.isClickable()) n = n.getParent();
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) lastTap = SystemClock.elapsedRealtime();
    }

    private AccessibilityNodeInfo find(AccessibilityNodeInfo n, boolean editable) {
        if (n == null) return null;
        if (editable ? n.isEditable() : isSearch(n.getText()) || isSearch(n.getContentDescription())) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = find(n.getChild(i), editable);
            if (f != null) return f;
        }
        return null;
    }

    private boolean isSearch(CharSequence s) { return s != null && s.toString().trim().equalsIgnoreCase("search"); }

    @Override public void onInterrupt() {}
}
