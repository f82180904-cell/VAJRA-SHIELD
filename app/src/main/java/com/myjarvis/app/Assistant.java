package com.myjarvis.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Dimaag: samjho, plan banao, ek-ek karke chalao, jaancho, aur sach-sach batao. */
final class Assistant {
    private static Assistant instance;
    private final Context c;
    private Result pending;
    private int generation;

    private Assistant(Context context) {
        c = context.getApplicationContext();
    }

    static Assistant get(Context context) {
        if (instance == null) instance = new Assistant(context);
        return instance;
    }

    boolean waiting() {
        return pending != null;
    }

    void dropPending() {
        pending = null;
    }

    /** Sab kuch turant roko. */
    void stopAll() {
        generation++;
        pending = null;
        Agent.get(c).stop();
        Speaker.stop();
    }

    void handle(String text, Result.Done done) {
        List<Cmd> cmds = Parser.parse(text, Prefs.name(c));
        Cmd first = cmds.get(0);
        boolean memory = first.type == Cmd.Type.REMEMBER || first.type == Cmd.Type.RECALL;
        Store.chat(c, true, text, memory && !Prefs.flag(c, "aiMemory", false));
        Bus.message(true, text);
        Bus.state(Bus.State.EXECUTING, text);

        if (first.type == Cmd.Type.STOP) {
            boolean had = pending != null;
            stopAll();
            finish(Result.ok(had ? "ठीक है, रहने देती हूँ।" : "ठीक है, रोक दिया।"), done);
            return;
        }
        Result waiting = pending;
        pending = null;
        if (waiting != null && first.type != Cmd.Type.CRISIS) {
            int gen = generation;
            Result.Done after = r -> {
                if (gen == generation) finish(r, done);
            };
            if (waiting.confirm != null) {
                if (Safety.yes(text)) {
                    waiting.confirm.run(after);
                    return;
                }
                if (Safety.no(text)) {
                    finish(Result.ok("ठीक है, नहीं करती।"), done);
                    return;
                }
                // na haan, na na: purana sawal chhodkar naya command samjho
            } else if (waiting.slot != null
                    && !(waiting.chatSlot && first.type != Cmd.Type.UNKNOWN && first.type != Cmd.Type.SAD)) {
                if (Safety.no(text) && text.trim().split("\\s+").length <= 3) {
                    finish(Result.ok("ठीक है, रहने देती हूँ।"), done);
                    return;
                }
                waiting.slot.run(text, after);
                return;
            }
        }
        steps(cmds, 0, "", false, generation, done);
    }

    /** "जी, बोलिए" ke baad ka jawab: naya command. */
    void fresh(String text, Result.Done done) {
        steps(Parser.parse(text, Prefs.name(c)), 0, "", false, generation, done);
    }

    /** Scheduled task: user ne pehle hi bola tha. */
    void runScheduled(String command) {
        Bus.message(false, "⏰ " + command);
        List<Cmd> cmds = Parser.parse(command, Prefs.name(c));
        steps(cmds, 0, "", false, generation, r -> Voice.get(c).deliver(r));
    }

    private void finish(Result r, Result.Done done) {
        if (r.waiting()) pending = r;
        String shown = r.show.isEmpty() ? r.say : r.say + "\n\n" + r.show;
        if (!shown.trim().isEmpty()) {
            Store.chat(c, false, r.secret ? "(स्क्रीन/notification पढ़कर सुनाया)" : shown, r.secret);
            Bus.message(false, shown);
        }
        done.done(r);
    }

    private void steps(List<Cmd> cmds, int i, String said, boolean fromAi, int gen, Result.Done done) {
        if (gen != generation) return;
        Cmd cmd = cmds.get(i);
        if (cmd.type == Cmd.Type.UNKNOWN) {
            brain(cmd.raw, done);
            return;
        }
        Result.Done after = r -> {
            if (gen != generation) return;
            Store.log(c, cmd.raw, r.secret ? "पढ़कर सुनाया" : (r.ok ? "" : "नहीं हुआ: ") + r.say);
            proceed(cmds, i, said, fromAi, gen, r, done);
        };
        // AI ne khud call ya send dabane ko kaha ho to pehle user se poochho
        if (fromAi && (cmd.type == Cmd.Type.CALL
                || (cmd.type == Cmd.Type.TAP && Safety.riskyLabel(cmd.target)))) {
            String what = cmd.type == Cmd.Type.CALL ? cmd.target + " को कॉल करूँ" : "'" + cmd.target + "' दबाऊँ";
            after.done(Result.confirm("क्या मैं " + what + "? हाँ या ना?", d -> Actions.run(c, cmd, d)));
            return;
        }
        Bus.state(Bus.State.EXECUTING, cmds.size() > 1 ? "कदम " + (i + 1) + "/" + cmds.size() + ": " + cmd.raw : cmd.raw);
        Actions.run(c, cmd, after);
    }

    private void proceed(List<Cmd> cmds, int i, String said, boolean fromAi, int gen, Result r, Result.Done done) {
        boolean last = i == cmds.size() - 1;
        if (r.waiting()) {
            // jawab milne ke baad bache hue kadam bhi poore karo
            Result wrapped = r.confirm != null
                    ? Result.confirm(r.say, d -> r.confirm.run(next -> proceed(cmds, i, "", fromAi, gen, next, d)))
                    : Result.ask(r.say, (t, d) -> r.slot.run(t, next -> proceed(cmds, i, "", fromAi, gen, next, d)));
            wrapped.chatSlot = r.chatSlot;
            finish(wrapped, done);
            return;
        }
        String total = (said + " " + r.say).trim();
        if (!r.ok || last) {
            String summary = !r.ok && cmds.size() > 1 ? (said + " कदम " + (i + 1) + " पर रुक गई: " + r.say).trim() : total;
            Result end = r.ok ? Result.ok(summary) : Result.fail(summary);
            end.show = r.show;
            end.secret = r.secret;
            finish(end, done);
            return;
        }
        // padha hua niji text aakhri jawab mein jodne ke bajay abhi suna do
        if (r.secret) {
            Bus.message(false, r.say);
            Speaker.say(c, r.say, () -> steps(cmds, i + 1, said, fromAi, gen, done));
            return;
        }
        Bus.MAIN.postDelayed(() -> steps(cmds, i + 1, total, fromAi, gen, done), Math.max(300, r.wait));
    }

    void chatReply(String text, Result.Done done) {
        if (!Gemini.ready(c)) {
            done.done(Result.ok("अच्छा। मैं यहीं हूँ, कुछ चाहिए तो बताइए।"));
            return;
        }
        brain(text, done);
    }

    private String systemPrompt() {
        StringBuilder s = new StringBuilder();
        s.append("You are ").append(Prefs.name(c)).append(", a warm, cheerful female voice assistant on an Android phone in India. ")
                .append("Reply in simple, natural Hindi written in Devanagari (app and brand names may stay in English). ")
                .append("Replies are spoken aloud, so keep them to 1-3 short sentences. Show real feeling: be kind, playful and encouraging. ")
                .append("You are a helpful assistant, not a romantic partner; do not encourage the user to depend only on you. ")
                .append("If the user hints at self-harm or suicide, respond with care, give Tele-MANAS 14416 and emergency 112, ")
                .append("urge them to reach a trusted person, and never describe methods. ")
                .append("Respond ONLY with JSON: {\"say\":\"spoken reply\",\"text\":\"optional long content to show on screen, like a script\",")
                .append("\"commands\":[],\"screen_goal\":\"\"}. ")
                .append("commands: phone actions in simple Hinglish, only those the user actually asked for. Understood examples: ")
                .append("\"youtube kholo\", \"youtube par X chalao\", \"google par X search karo\", \"X search karke pehla result kholo\", ")
                .append("\"papa ko call karo\", \"rahul ko whatsapp par message bhejo ki X\", \"gemini mein likho X\", ")
                .append("\"4 baje youtube kholo\", \"10 minute baad torch band karo\", \"subah 7 baje alarm lagao\", ")
                .append("\"yaad rakho ki X\", \"torch jalao\", \"volume 50 percent\", \"type karo X\", \"X par click karo\", ")
                .append("\"neeche scroll karo\", \"back jao\". ")
                .append("screen_goal: only when the task needs several taps inside apps that the commands cannot do; ")
                .append("describe the goal in English. Never use it for banking, payments or passwords. ")
                .append("Never say a phone action is already done; the app reports the real result. ")
                .append("Current local time: ")
                .append(new SimpleDateFormat("EEEE, d MMMM yyyy, HH:mm", Locale.ENGLISH).format(new Date())).append('.');
        if (Prefs.flag(c, "aiMemory", false)) {
            JSONArray memories = Store.list(c, Store.MEMORIES);
            if (memories.length() > 0) s.append(" Things the user asked you to remember:");
            for (int i = Math.max(0, memories.length() - 20); i < memories.length(); i++) {
                s.append(" - ").append(memories.optJSONObject(i).optString("text"));
            }
        }
        return s.toString();
    }

    private void brain(String text, Result.Done done) {
        if (!Gemini.ready(c)) {
            finish(Result.fail("ये मुझे समझ नहीं आया। Settings में AI key डाल देंगे तो मैं हर तरह की बात और काम समझ लूँगी।"), done);
            return;
        }
        Bus.state(Bus.State.THINKING, "सोच रही हूँ…");
        JSONArray contents = new JSONArray();
        JSONArray chat = Store.list(c, Store.CHAT);
        for (int i = Math.max(0, chat.length() - 10); i < chat.length() - 1; i++) {
            JSONObject m = chat.optJSONObject(i);
            if (m.optBoolean("hidden")) continue;
            if (contents.length() == 0 && !m.optBoolean("user")) continue;
            contents.put(Gemini.turn(m.optBoolean("user"), m.optString("text")));
        }
        contents.put(Gemini.turn(true, text));
        int gen = generation;
        Gemini.ask(c, systemPrompt(), contents, (answer, error) -> {
            if (gen != generation) return;
            if (error != null) {
                finish(Result.fail(error), done);
                return;
            }
            JSONObject o = Gemini.json(answer);
            if (o == null) {
                finish(Result.ok(answer), done);
                return;
            }
            String say = o.optString("say");
            String show = o.optString("text");
            List<Cmd> cmds = new ArrayList<>();
            for (String line : Gemini.strings(o.optJSONArray("commands"))) {
                for (Cmd cmd : Parser.parse(line, Prefs.name(c))) {
                    if (cmd.type != Cmd.Type.UNKNOWN && cmd.type != Cmd.Type.STOP) cmds.add(cmd);
                }
            }
            String goal = o.optString("screen_goal").trim();
            if (!cmds.isEmpty()) {
                steps(cmds, 0, say, true, gen, r -> {
                    if (!show.isEmpty()) Bus.message(false, show);
                    done.done(r);
                });
            } else if (!goal.isEmpty()) {
                Agent.get(c).start(goal, r -> finish(r, done));
            } else {
                Result r = Result.ok(say);
                r.show = show;
                finish(r, done);
            }
        });
    }
}
