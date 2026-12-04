package com.milo.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 96, 48, 48);
        TextView title = new TextView(this);
        title.setText("Milo\nSay: Milo open WhatsApp\nMilo send hi msg to Raguraj");
        title.setTextSize(20);
        l.addView(title);
        button(l, "1. Allow mic and contacts", () -> requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
                "android.permission.POST_NOTIFICATIONS"}, 1));
        button(l, "2. Allow display over other apps", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        button(l, "3. Allow auto send (turn on Milo)", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button(l, "4. Keep running in background", () -> startActivity(new Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
        button(l, "5. Start listening", () -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0) {
                Toast.makeText(this, "Allow the mic first", Toast.LENGTH_LONG).show();
                return;
            }
            startForegroundService(new Intent(this, MiloService.class));
        });
        button(l, "Stop listening", () -> stopService(new Intent(this, MiloService.class)));
        EditText input = new EditText(this);
        input.setHint("Or type a command: open YouTube");
        l.addView(input);
        button(l, "Run typed command", () ->
                new Actions(this).run(Command.parse(input.getText().toString()),
                        s -> Toast.makeText(this, s, Toast.LENGTH_LONG).show()));
        EditText key = new EditText(this);
        key.setHint("Paste Gemini API key (for AI)");
        key.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setText(Brain.prefs(this).getString("key", ""));
        l.addView(key);
        button(l, "Save AI key", () -> {
            Brain.prefs(this).edit().putString("key", key.getText().toString().trim()).apply();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        });
        ScrollView scroll = new ScrollView(this);
        scroll.addView(l);
        setContentView(scroll);
    }
    private void button(LinearLayout l, String text, Runnable r) {
        Button x = new Button(this);
        x.setText(text);
        x.setOnClickListener(v -> r.run());
        l.addView(x);
    }
}
