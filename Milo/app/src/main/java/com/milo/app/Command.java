package com.milo.app;

import java.util.regex.*;

/** Turns a sentence into an action. */
public class Command {
    public final String type, target, message;
    Command(String type, String target, String message) {
        this.type = type; this.target = target; this.message = message;
    }
    static final Pattern SEND = Pattern.compile("\\bsend (.+) to (.+)$", Pattern.CASE_INSENSITIVE);
    static final Pattern OPEN = Pattern.compile("\\bopen (.+)$", Pattern.CASE_INSENSITIVE);

    static final Pattern PLAY = Pattern.compile("\\bopen (.+?) and (?:play|search(?: for)?) (.+)$", Pattern.CASE_INSENSITIVE);
    static final Pattern PLAY_ON = Pattern.compile("\\bplay (.+) (?:on|in) (.+)$", Pattern.CASE_INSENSITIVE);

    static Command play(String app, String title) {
        return new Command("play", app.trim(), title.replaceAll("(?i) (web series|series|movie)$", "").trim());
    }

    public static Command parse(String text) {
        String t = text.trim().replaceAll("[.?!]+$", "");
        Matcher m = SEND.matcher(t);
        if (m.find()) {
            String msg = m.group(1).replaceAll("(?i)^(a )?(msg|message) ", "")
                    .replaceAll("(?i) (msg|message)$", "");
            String who = m.group(2).replaceAll("(?i) (on|in) whatsapp$", "");
            return new Command("send", who.trim(), msg.trim());
        }
        m = PLAY.matcher(t);
        if (m.find()) return play(m.group(1), m.group(2));
        m = PLAY_ON.matcher(t);
        if (m.find()) return play(m.group(2), m.group(1));
        m = OPEN.matcher(t);
        if (m.find()) return new Command("open", m.group(1).replaceAll("(?i) app$", "").trim(), "");
        if (t.toLowerCase().matches(".*\\btime\\b.*")) return new Command("time", "", "");
        return new Command("unknown", "", "");
    }
}
