package com.milo.app;

import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Consumer;

class Actions {
    private final Context c;
    Actions(Context c) { this.c = c; }

    void run(Command cmd, Consumer<String> say) {
        try {
            switch (cmd.type) {
                case "open": open(cmd.target, say); break;
                case "play":
                    if (cmd.target.toLowerCase().replace(" ", "").contains("hotstar")) {
                        SendService.query = cmd.message;
                        SendService.searchUntil = android.os.SystemClock.elapsedRealtime() + 25000;
                        open(cmd.target, say);
                    } else {
                        open(cmd.target, s -> say.accept(s + ". Please search " + cmd.message + " there"));
                    }
                    break;
                case "send": send(cmd.target, cmd.message, say); break;
                case "chat": say.accept(cmd.message); break;
                case "time": say.accept("It is " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date())); break;
                default: say.accept("Sorry, I don't know that command");
            }
        } catch (Exception e) {
            say.accept("Sorry, that did not work");
        }
    }

    private void open(String name, Consumer<String> say) {
        PackageManager pm = c.getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String want = name.toLowerCase().replace(" ", "");
        String exact = null, partial = null;
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            String label = r.loadLabel(pm).toString().toLowerCase().replace(" ", "");
            if (label.equals(want)) exact = r.activityInfo.packageName;
            else if (label.contains(want)) partial = r.activityInfo.packageName;
        }
        String pkg = exact != null ? exact : partial;
        if (pkg == null) { say.accept("I could not find " + name); return; }
        say.accept("Opening " + name);
        c.startActivity(pm.getLaunchIntentForPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void send(String who, String msg, Consumer<String> say) {
        // Exact contact name first, then a partial match only if it is the only one
        Set<String> exact = new HashSet<>(), partial = new HashSet<>();
        try (Cursor k = c.getContentResolver().query(Phone.CONTENT_URI,
                new String[]{Phone.DISPLAY_NAME, Phone.NUMBER}, null, null, null)) {
            while (k != null && k.moveToNext()) {
                String name = k.getString(0), num = k.getString(1);
                if (name == null || num == null) continue;
                String digits = num.replaceAll("[^0-9]", "");
                if (num.trim().startsWith("+")) { }
                else if (digits.length() == 10) digits = "91" + digits;
                else if (digits.length() == 11 && digits.startsWith("0")) digits = "91" + digits.substring(1);
                if (name.equalsIgnoreCase(who)) exact.add(digits);
                else if (name.toLowerCase().contains(who.toLowerCase())) partial.add(digits);
            }
        }
        Set<String> found = exact.isEmpty() ? partial : exact;
        if (found.isEmpty()) { say.accept("I could not find " + who + " in contacts"); return; }
        if (found.size() > 1) { say.accept("More than one number matches " + who); return; }
        Uri u = Uri.parse("https://wa.me/" + found.iterator().next() + "?text=" + Uri.encode(msg));
        if (!exact.isEmpty()) {
            SendService.expected = msg;
            SendService.sendUntil = android.os.SystemClock.elapsedRealtime() + 8000;
        }
        say.accept("Message for " + who);
        c.startActivity(new Intent(Intent.ACTION_VIEW, u).setPackage("com.whatsapp")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
