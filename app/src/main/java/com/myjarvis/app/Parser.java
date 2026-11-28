package com.myjarvis.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Boli hui baat ko command(s) mein badalta hai. Poora vaakya ratne ke bajay
 * zaroori shabd pakadta hai, taaki "zara", "na", "mujhe" jaise shabd se kaam na ruke.
 * Pure Java: computer par test ho sakta hai.
 */
public final class Parser {

    /** Ek shabd: jaisa bola gaya (orig) aur milane wala roop (n, bina space). */
    private static final class Tok {
        final String orig;
        final String n;

        Tok(String orig, String n) {
            this.orig = orig;
            this.n = n;
        }
    }

    private final List<Tok> toks;
    private final String raw;
    private final String s;

    private Parser(List<Tok> toks) {
        this.toks = toks;
        StringBuilder n = new StringBuilder();
        StringBuilder o = new StringBuilder();
        for (Tok t : toks) {
            if (n.length() > 0) {
                n.append(' ');
                o.append(' ');
            }
            n.append(t.n);
            o.append(t.orig);
        }
        s = n.toString();
        raw = o.toString();
    }

    // ------------------------------------------------------------ entry

    public static List<Cmd> parse(String spoken, String assistantName) {
        List<Tok> toks = tokenize(spoken);
        toks = trim(toks, assistantName);
        if (toks.isEmpty()) {
            return Collections.singletonList(new Cmd(Cmd.Type.HELLO, ""));
        }
        return new Parser(toks).commands();
    }

    private static List<Tok> tokenize(String spoken) {
        String t = Text.nfc(spoken);
        t = t.replaceAll("(?i)\\ba\\.m\\.?", "am").replaceAll("(?i)\\bp\\.m\\.?", "pm");
        t = t.replaceAll("(?i)(\\d)(am|pm)\\b", "$1 $2");
        t = t.replaceAll("(?i)what['’]?s ?app", "whatsapp").replaceAll("(?i)you tube", "youtube");
        t = t.replaceAll("(?i)flash light", "flashlight").replaceAll("(?i)wi[- ]fi", "wifi");
        t = t.replaceAll("(?i)blue tooth", "bluetooth").replaceAll("(?i)chat gpt", "chatgpt");
        t = t.replace("वाई फाई", "wifi").replace("व्हाट्स एप", "whatsapp").replace("यू ट्यूब", "youtube");
        t = t.replaceAll("['’\"“”()]", "");
        t = t.replaceAll("[,!?।;]", " ");
        t = t.replaceAll("(?<!\\S)[.:]+|[.:]+(?!\\S)", " ");
        List<Tok> list = new ArrayList<>();
        for (String w : t.trim().split("\\s+")) {
            if (w.isEmpty()) continue;
            String n = Text.latin(w).replaceAll("\\s+", "");
            if (n.isEmpty()) continue;
            list.add(new Tok(w, n));
        }
        return merge(list);
    }

    /** "khol do", "khol dena", "kar dijiye" jaise roopon ko ek shabd banata hai. */
    private static List<Tok> merge(List<Tok> in) {
        Set<String> helpers = new HashSet<>(Arrays.asList(
                "do", "dena", "de", "dijiye", "dijie", "denaa", "doge", "dogi"));
        List<Tok> out = new ArrayList<>();
        for (int i = 0; i < in.size(); i++) {
            Tok t = in.get(i);
            String root = canonical(t.n);
            boolean next = i + 1 < in.size() && helpers.contains(in.get(i + 1).n);
            if (next && isVerbStem(t.n)) {
                out.add(new Tok(t.orig + " " + in.get(i + 1).orig, canonical(stem(t.n))));
                i++;
            } else if (!root.equals(t.n)) {
                out.add(new Tok(t.orig, root));
            } else {
                out.add(t);
            }
        }
        return out;
    }

    private static boolean isVerbStem(String w) {
        return w.matches("khol|kar|karke|laga|bhej|likh|chala|bata|suna|baja|dikha|dila|utha|jaga|rakh|puch|padh|daba|ruk|hata|badha|ghata|bujha|jala");
    }

    private static String stem(String w) {
        switch (w) {
            case "khol": return "kholo";
            case "kar": case "karke": return "karo";
            case "laga": return "lagao";
            case "bhej": return "bhejo";
            case "likh": return "likho";
            case "chala": return "chalao";
            case "bata": return "batao";
            case "suna": return "sunao";
            case "baja": return "bajao";
            case "dikha": return "dikhao";
            case "dila": return "dilao";
            case "utha": return "uthao";
            case "jaga": return "jagao";
            case "rakh": return "rakho";
            case "puch": return "pucho";
            case "padh": return "padho";
            case "daba": return "dabao";
            case "hata": return "hatao";
            case "badha": return "badhao";
            case "ghata": return "ghatao";
            case "bujha": return "bujhao";
            case "jala": return "jalao";
            default: return w;
        }
    }

    private static String canonical(String w) {
        switch (w) {
            case "kardo": case "karna": case "karen": case "karein": case "kariye": case "kijiye": case "kijie":
            case "karado": case "karde": case "kardena": case "krdo": case "kro": return "karo";
            case "kholna": case "kholiye": case "kholen": case "kholdo": case "kholdena": case "kholie": return "kholo";
            case "lagana": case "lagaiye": case "lagado": case "lagadena": return "lagao";
            case "bhejna": case "bhejiye": case "bhejdo": case "bhejdena": return "bhejo";
            case "likhna": case "likhiye": case "likhdo": case "likhdena": return "likho";
            case "chalana": case "chalaiye": case "chalado": return "chalao";
            case "batana": case "bataiye": case "batado": case "batadena": case "bataye": return "batao";
            case "sunana": case "sunaiye": case "sunado": return "sunao";
            case "dilana": case "dilaiye": case "dilado": return "dilao";
            case "uthana": case "uthado": return "uthao";
            case "jagana": case "jagado": return "jagao";
            case "dikhana": case "dikhaiye": return "dikhao";
            case "dhoondo": case "dhundiye": case "dhundho": case "dundo": return "dhundo";
            case "rakhna": case "rakhiye": return "rakho";
            case "puchna": case "puchho": return "pucho";
            case "message": case "msg": case "massage": case "mesage": return "message";
            case "watsapp": case "whatsap": case "watsap": case "vhatsaep": return "whatsapp";
            case "yutyub": case "utube": return "youtube";
            case "open": case "opan": return "open";
            default: return w;
        }
    }

    private static List<Tok> trim(List<Tok> toks, String name) {
        Set<String> lead = new HashSet<>(Arrays.asList(
                "hey", "ok", "okay", "please", "plz", "zara", "suno", "sun", "are", "arre", "arey", "yaar",
                "bhai", "accha", "achha", "acha", "ha", "haan", "han", "ji", "oye", "toh"));
        Set<String> tail = new HashSet<>(Arrays.asList(
                "na", "please", "plz", "yaar", "bhai", "ji", "zara"));
        List<Tok> out = new ArrayList<>(toks);
        // "kya tum youtube khol sakte ho" ek vinti hai: aage-peeche ke vinti wale shabd hatao
        int size = out.size();
        boolean doubleKya = false;
        for (int i = 1; i < size; i++) doubleKya |= out.get(i).n.equals("kya") && out.get(i - 1).n.equals("kya");
        if (!doubleKya && size > 3 && out.get(size - 2).n.matches("sakte|sakti") && out.get(size - 1).n.matches("ho|hain|hai")) {
            out.remove(size - 1);
            out.remove(size - 2);
            while (out.size() > 1 && (isName(out.get(0).n, name) || out.get(0).n.matches("kya|tum|aap"))) out.remove(0);
        }
        while (!out.isEmpty() && (isName(out.get(0).n, name)
                || (lead.contains(out.get(0).n) && out.size() > 1))) {
            out.remove(0);
        }
        boolean writing = false;
        for (Tok t : out) writing |= t.n.matches("message|sms|whatsapp|likho|type|bolo|saying|pucho");
        while (!writing && out.size() > 1
                && (isName(out.get(out.size() - 1).n, name) || tail.contains(out.get(out.size() - 1).n))) {
            out.remove(out.size() - 1);
        }
        return out;
    }

    /** Kya ye shabd assistant ka naam hai? */
    public static boolean isName(String word, String name) {
        String w = Text.skeleton(word);
        if (w.isEmpty()) return false;
        for (String n : new String[]{name == null ? "" : name, "jarvis", "aurix"}) {
            for (String part : n.trim().split("\\s+")) {
                if (!part.isEmpty() && Text.squash(word).equals(Text.squash(part))) return true;
            }
        }
        return w.equals("jrvs") || w.equals("jrbs");
    }

    // ------------------------------------------------------------ helpers

    private boolean has(String words) {
        return Pattern.compile("(?<![^ ])(?:" + words + ")(?![^ ])").matcher(s).find();
    }

    private boolean is(String regex) {
        return s.matches(regex);
    }

    private int index(String words) {
        return index(words, 0);
    }

    private int index(String words, int from) {
        Pattern p = Pattern.compile(words);
        for (int i = from; i < toks.size(); i++) {
            if (p.matcher(toks.get(i).n).matches()) return i;
        }
        return -1;
    }

    private String join(int from, int to) {
        StringBuilder b = new StringBuilder();
        for (int i = Math.max(0, from); i < Math.min(to, toks.size()); i++) {
            if (b.length() > 0) b.append(' ');
            b.append(toks.get(i).orig);
        }
        return b.toString();
    }

    /** Diye gaye shabd hata kar bacha hua text (jaisa bola gaya). */
    private String without(String words) {
        return without(0, toks.size(), words);
    }

    private String without(int from, int to, String words) {
        Pattern p = Pattern.compile(words);
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (p.matcher(toks.get(i).n).matches()) continue;
            if (b.length() > 0) b.append(' ');
            b.append(toks.get(i).orig);
        }
        return b.toString();
    }

    private Cmd cmd(Cmd.Type type) {
        return new Cmd(type, raw);
    }

    private static List<Cmd> one(Cmd c) {
        List<Cmd> list = new ArrayList<>();
        list.add(c);
        return list;
    }

    private static final String FILLER =
            "mujhe|mera|meri|mere|ko|zara|jara|abhi|ek|the|a|an|my|me|toh|to|bhi|hai|wala|wali|app|application|please|na|ji|ise|isko|usko|yah|ye|yeh";

    // ------------------------------------------------------------ main

    private List<Cmd> commands() {
        Cmd c = urgent();
        if (c != null) return one(c);

        c = memoryAndTriggers();
        if (c != null) return one(c);

        c = scheduled();
        if (c != null) return one(c);

        List<Cmd> multi = multiStep();
        if (multi != null) return multi;

        return one(single());
    }

    private Cmd urgent() {
        boolean media = has("gaana|gana|song|play|chalao|bajao|youtube|trailer|movie|squad");
        if ((has("suicide|khudkushi|atmahatya|aatmahatya") && !has("suicide squad"))
                || has("(?:marna|mar jana|mar jaana) (?:chahta|chahti)|marne ka (?:man|mann)")
                || (!media && has("mar (?:jana|jaana|jaun|jaaun|jaunga|jaungi)"))
                || has("(?:jeene|jine) ka (?:man|mann) (?:nahi|nahin)|(?:jeena|jina) (?:nahi|nahin)|kill myself|end my life|khud ko (?:nuksan|khatam|hurt|khtm)|zindagi khatam")) {
            return cmd(Cmd.Type.CRISIS);
        }
        if (toks.size() <= 4 && is("(?:(?:ab|sab|bas) )?(?:bas|ruko|ruk jao|ruk|stop|chup|chup ho jao|chup raho|cancel|shant|band ho jao|rehne do|kuch nahi|kuch nahin|stop karo|ruk jaiye|emergency stop)(?: (?:karo|jao|sab))?")) {
            return cmd(Cmd.Type.STOP);
        }
        return null;
    }

    private Cmd memoryAndTriggers() {
        if (is("(?:tumhe |aapko )?kya (?:kya )?yaad hai.*") || has("what do you remember|memory dikhao|yaadein dikhao")) {
            return cmd(Cmd.Type.RECALL);
        }
        Matcher m = Pattern.compile("^(?:yaad rakho|yaad rakhna|remember)(?: (?:ki|that))? (.+)$").matcher(s);
        if (m.matches()) {
            int from = toks.size() - m.group(1).split(" ").length;
            return cmd(Cmd.Type.REMEMBER).body(join(from, toks.size()));
        }
        int rakho = index("rakho|rakhna");
        if (rakho > 0 && toks.get(rakho - 1).n.equals("yaad")) {
            String body = (join(0, rakho - 1) + " " + without(rakho + 1, toks.size(), "ki")).trim();
            if (!body.isEmpty()) return cmd(Cmd.Type.REMEMBER).body(body);
        }

        // "jab headphone lagaun to music kholo", "battery 15 percent ho to batao"
        boolean headphone = has("headphone|headphones|earphone|earphones|earbuds");
        boolean charger = has("charger|charging");
        boolean conditional = has("jab|when|agar|if") || (has("battery") && has("\\d{1,2}%?") && has("ho|hone|pahunche|bache|reaches|par|pe"));
        if (conditional && (headphone || charger || has("battery"))) {
            Cmd t = cmd(Cmd.Type.TRIGGER);
            if (headphone) t.target("headphone");
            else if (charger) t.target("charger");
            else {
                t.target("battery");
                Matcher n = Pattern.compile("(\\d{1,2})").matcher(s);
                t.number = n.find() ? Integer.parseInt(n.group(1)) : 15;
            }
            int split = index("to|then|tab|toh");
            String action;
            if (split > 0 && split < toks.size() - 1) action = join(split + 1, toks.size());
            else {
                action = without("jab|when|agar|if|battery|headphone|headphones|earphone|earphones|earbuds|charger|charging|"
                        + "\\d+|percent|ho|hone|jaye|jaaye|lagaun|lagao|lage|lagaya|connect|karun|karu|par|pe|mein|i|my|reaches|pahunche|bache|mujhe|me");
            }
            if (action.isEmpty() || action.matches("(?i)(batao|bata|notify|बताओ)")) action = "batao";
            return t.body(action);
        }
        return null;
    }

    // ------------------------------------------------------------ time / schedule

    private static final class Time {
        final When when = new When();
        final Set<Integer> used = new HashSet<>();
        boolean clock;
    }

    private static final String[] NUMBERS = {"", "ek", "do", "teen", "char", "paanch", "chhe", "saat", "aath", "nau", "das", "gyarah", "barah"};

    private static int number(String w) {
        if (w.matches("\\d{1,4}")) return Integer.parseInt(w);
        for (int i = 1; i < NUMBERS.length; i++) if (NUMBERS[i].equals(w)) return i;
        switch (w) {
            case "one": return 1; case "two": return 2; case "three": return 3; case "four": return 4;
            case "five": return 5; case "six": return 6; case "seven": return 7; case "eight": return 8;
            case "nine": return 9; case "ten": return 10; case "eleven": return 11; case "twelve": return 12;
            case "pandrah": return 15; case "bees": return 20; case "tees": return 30;
            case "paintalis": return 45; case "pachas": return 50;
            default: return -1;
        }
    }

    private String at(int i) {
        return i >= 0 && i < toks.size() ? toks.get(i).n : "";
    }

    /** limit se pehle ke shabdon mein samay dhoondhta hai. */
    private Time time(int limit) {
        Time t = new Time();
        When w = t.when;
        int end = Math.min(limit, toks.size());
        int period = 0;   // 1 am, 2 dopahar, 3 pm, 4 raat
        for (int i = 0; i < end; i++) {
            String a = at(i);
            int n = number(a);
            String next = at(i + 1);
            if (n >= 0 && next.matches("second|seconds|sec|minute|minutes|min|ghanta|ghante|hour|hours")) {
                long secs = next.startsWith("s") ? n : next.startsWith("m") ? n * 60L : n * 3600L;
                w.afterSeconds += secs;
                t.used.add(i);
                t.used.add(i + 1);
                if (at(i + 2).matches("baad|mein|me|later|bad")) t.used.add(i + 2);
                if (at(i - 1).matches("in|after")) t.used.add(i - 1);
                i++;
                continue;
            }
            if (a.matches("aadha|aadhe") && next.matches("ghanta|ghante")) {
                w.afterSeconds += 1800;
                t.used.add(i);
                t.used.add(i + 1);
                if (at(i + 2).matches("baad|mein|me")) t.used.add(i + 2);
                i++;
                continue;
            }
            Matcher clock = Pattern.compile("(\\d{1,2})[:.](\\d{2})").matcher(a);
            if (clock.matches()) {
                w.hour = Integer.parseInt(clock.group(1));
                w.minute = Integer.parseInt(clock.group(2));
                t.clock = true;
                t.used.add(i);
            } else if (a.matches("saade|sade|sadhe|sawa|paune") && number(next) > 0) {
                int h = number(next);
                w.minute = a.equals("sawa") ? 15 : a.equals("paune") ? 45 : 30;
                w.hour = a.equals("paune") ? (h == 1 ? 12 : h - 1) : h;
                t.clock = true;
                t.used.add(i);
                t.used.add(i + 1);
                i++;
            } else if (a.matches("derh|dedh|dhai")) {
                w.hour = a.equals("dhai") ? 2 : 1;
                w.minute = 30;
                t.clock = true;
                t.used.add(i);
            } else if (n >= 0 && n <= 23 && next.matches("baje|bje|am|pm|oclock")) {
                w.hour = n;
                t.clock = true;
                t.used.add(i);
            } else if (n >= 0 && n <= 23 && at(i - 1).equals("at")) {
                w.hour = n;
                t.clock = true;
                t.used.add(i - 1);
                t.used.add(i);
            } else if (a.matches("baje|bje|oclock")) {
                t.used.add(i);
                if (number(next) > 0 && next.matches("\\d{2}")) {
                    w.minute = number(next);
                    t.used.add(i + 1);
                    i++;
                }
            } else if (a.matches("am|subah|savere|morning|pm|shaam|sham|evening|dopahar|afternoon|raat|night|tonight")) {
                period = a.matches("am|subah|savere|morning") ? 1 : a.matches("dopahar|afternoon") ? 2
                        : a.matches("raat|night|tonight") ? 4 : 3;
                t.used.add(i);
                if (at(i - 1).equals("har")) w.repeat = When.Repeat.DAILY;
            } else if (a.matches("kal|tomorrow")) {
                w.dayOffset = 1;
                t.used.add(i);
            } else if (a.equals("parso") || a.equals("parson")) {
                w.dayOffset = 2;
                t.used.add(i);
            } else if (a.matches("aaj|today")) {
                t.used.add(i);
            } else if (a.matches("roz|rozana|daily|everyday|rojana")) {
                w.repeat = When.Repeat.DAILY;
                t.used.add(i);
            } else if (a.matches("har|every")) {
                t.used.add(i);
                if (next.matches("din|day|subah|morning|shaam|evening|raat|night")) {
                    w.repeat = When.Repeat.DAILY;
                    if (next.matches("din|day")) t.used.add(i + 1);
                } else if (next.matches("hafte|week|haftey|saptah")) {
                    w.repeat = When.Repeat.WEEKLY;
                    t.used.add(i + 1);
                } else if (next.matches("mahine|month|maheene")) {
                    w.repeat = When.Repeat.MONTHLY;
                    t.used.add(i + 1);
                }
            } else if (a.equals("weekly")) {
                w.repeat = When.Repeat.WEEKLY;
                t.used.add(i);
            } else if (a.equals("monthly")) {
                w.repeat = When.Repeat.MONTHLY;
                t.used.add(i);
            } else {
                int day = weekday(a);
                if (day > 0) {
                    w.weekday = day;
                    t.used.add(i);
                    if (at(i - 1).matches("har|every")) w.repeat = When.Repeat.WEEKLY;
                }
            }
        }
        // "ko/par/ke" jo samay ke saath chipke hon
        for (int i = 0; i < end; i++) {
            if (at(i).matches("ko|par|pe|ke|at") && t.used.contains(i - 1)) t.used.add(i);
        }
        if (t.clock) {
            if (w.hour > 23 || w.minute > 59) t.clock = false;
            if (period == 1 && w.hour == 12) w.hour = 0;
            if (period == 2 && w.hour < 10) w.hour += 12;
            if (period == 3 && w.hour < 12) w.hour += 12;
            if (period == 4) {
                if (w.hour == 12) w.hour = 0;
                else if (w.hour >= 6 && w.hour < 12) w.hour += 12;
            }
            w.exactPeriod = period != 0 || w.hour > 12;
        }
        return t;
    }

    private static int weekday(String w) {
        if (w.matches("sunday|ravivar|itvar|itwar")) return 1;
        if (w.matches("monday|somvar|somwar")) return 2;
        if (w.matches("tuesday|mangalvar|mangalwar")) return 3;
        if (w.matches("wednesday|budhvar|budhwar")) return 4;
        if (w.matches("thursday|guruvar|guruwar")) return 5;
        if (w.matches("friday|shukravar|shukrawar")) return 6;
        if (w.matches("saturday|shanivar|shaniwar")) return 7;
        return 0;
    }

    /** Message/likhne wali baat kahan se shuru hoti hai: uske andar ka samay schedule nahi hai. */
    private int bodyStart() {
        boolean writing = has("message|sms|email|mail|whatsapp|likho|type|pucho|bolo");
        if (!writing) return toks.size();
        int verb = index("bhejo|likho|bolo|pucho|type|saying|that|ki");
        return verb < 0 ? toks.size() : verb + 1;
    }

    private Cmd scheduled() {
        boolean alarmWords = has("alarm|alarms") || has("uthao|jagao|wake");
        boolean reminder = has("remind|reminder") || (has("yaad") && has("dilao|dila|karao"));
        boolean timer = has("timer");
        Time t = time(reminder || alarmWords || timer ? toks.size() : bodyStart());
        When w = t.when;

        if (timer) {
            Cmd c = cmd(Cmd.Type.TIMER);
            c.number = (int) w.afterSeconds;
            return c;
        }
        if (alarmWords) {
            if (has("band|hatao|cancel|delete|dikhao|show")) return cmd(Cmd.Type.SHOW_ALARMS);
            if (!t.clock) {
                if (w.afterSeconds > 0) {
                    Cmd c = cmd(Cmd.Type.TIMER);
                    c.number = (int) w.afterSeconds;
                    return c;
                }
                int i = index("\\d{1,2}");
                if (i >= 0 && number(at(i)) <= 23) {
                    w.hour = number(at(i));
                    t.clock = true;
                }
            }
            Cmd c = cmd(Cmd.Type.ALARM);
            if (t.clock) c.when = w;
            return c;
        }
        boolean hasTime = t.clock || w.afterSeconds > 0;
        if (reminder) {
            StringBuilder what = new StringBuilder();
            for (int i = 0; i < toks.size(); i++) {
                if (t.used.contains(i) || at(i).matches("remind|reminder|yaad|dilao|dila|karao|mujhe|me|to|ka|ki|ke|set|karo|lagao|ek|please|about")) continue;
                if (what.length() > 0) what.append(' ');
                what.append(toks.get(i).orig);
            }
            Cmd c = cmd(Cmd.Type.REMINDER).body(what.toString());
            if (hasTime) c.when = w;
            return c;
        }
        if (!hasTime) return null;
        if (is("(?:abhi )?(?:kya )?(?:time|kitne baje).*")) return null;

        List<Tok> rest = new ArrayList<>();
        for (int i = 0; i < toks.size(); i++) {
            if (!t.used.contains(i)) rest.add(toks.get(i));
        }
        while (!rest.isEmpty() && rest.get(0).n.matches("ko|par|pe|aur|and|mujhe|toh|to")) rest.remove(0);
        while (!rest.isEmpty() && rest.get(rest.size() - 1).n.matches("hai|aur|and")) rest.remove(rest.size() - 1);
        if (rest.isEmpty()) {
            Cmd c = cmd(Cmd.Type.ALARM);
            c.when = w;
            return c;
        }
        Parser inner = new Parser(rest);
        Cmd c = cmd(Cmd.Type.SCHEDULE).body(inner.raw);
        c.when = w;
        return c;
    }

    // ------------------------------------------------------------ multi step

    private static final String AI_APPS = "gemini|chatgpt|claude|copilot|perplexity";

    private List<Cmd> multiStep() {
        // "youtube kholkar ... search karo" / "chrome khol kar ..."
        Cmd ai = aiApp();
        if (ai != null) return one(ai);

        int limit = bodyStart();
        for (int i = 1; i < toks.size() - 1; i++) {
            String w = at(i);
            int leftEnd = -1;
            int rightStart = -1;
            if (w.matches("phir|fir|then")) {
                leftEnd = at(i - 1).matches("aur|and|uske") ? i - 1 : i;
                rightStart = at(i + 1).matches("baad") ? i + 2 : i + 1;
            } else if (w.equals("uske") && at(i + 1).matches("baad")) {
                leftEnd = at(i - 1).matches("aur|and") ? i - 1 : i;
                rightStart = i + 2;
            } else if (w.matches("aur|and") && !at(i + 1).matches("phir|fir|then|uske")) {
                leftEnd = i;
                rightStart = i + 1;
            } else if (w.matches("kholkar|khol") && i + 1 < toks.size()) {
                leftEnd = i + 1;
                rightStart = at(i + 1).equals("kar") ? i + 2 : i + 1;
            } else if (w.equals("karo") && at(i - 1).matches("open")) {
                leftEnd = i + 1;
                rightStart = i + 1;
            }
            if (leftEnd <= 0 || rightStart >= toks.size() || leftEnd > limit) continue;

            List<Tok> left = new ArrayList<>(toks.subList(0, leftEnd));
            if (left.get(left.size() - 1).n.equals("kar")) left.remove(left.size() - 1);
            if (left.isEmpty()) continue;
            Tok last = left.get(left.size() - 1);
            if (last.n.matches("kholkar|khol")) left.set(left.size() - 1, new Tok(last.orig, "kholo"));
            List<Tok> right = new ArrayList<>(toks.subList(rightStart, toks.size()));
            if (!right.isEmpty() && right.get(0).n.equals("kar")) right.remove(0);
            if (right.isEmpty()) continue;

            Cmd a = new Parser(left).single();
            if (a.type == Cmd.Type.UNKNOWN) continue;
            List<Cmd> rest = new Parser(right).commands();
            if (rest.get(0).type == Cmd.Type.UNKNOWN) continue;

            if (a.type == Cmd.Type.OPEN_APP) {
                String app = Text.squash(a.target);
                Cmd b = rest.get(0);
                if (app.equals("youtube") && (b.type == Cmd.Type.SEARCH || b.type == Cmd.Type.PLAY_SONG
                        || b.type == Cmd.Type.YOUTUBE)) {
                    Cmd y = cmd(Cmd.Type.YOUTUBE).target(b.target);
                    y.number = b.type == Cmd.Type.PLAY_SONG ? 1 : b.number;
                    rest.set(0, y);
                    return rest;
                }
                if ((app.equals(Text.squash("chrome")) || app.equals(Text.squash("google")))
                        && (b.type == Cmd.Type.SEARCH || b.type == Cmd.Type.SEARCH_FIRST || b.type == Cmd.Type.WEBSITE
                        || b.type == Cmd.Type.OPEN_URL)) {
                    return rest;
                }
            }
            List<Cmd> all = new ArrayList<>();
            all.add(a);
            all.addAll(rest);
            return all;
        }
        return null;
    }

    /** "gemini kholo aur ye script likho": AI app mein prompt likhna. */
    private Cmd aiApp() {
        int app = index(AI_APPS);
        if (app < 0) return null;
        if (has("message|whatsapp|sms|call")) return null;
        String drop = "ko|par|pe|mein|kholo|khol|kholkar|open|kar|karo|aur|and|se|app|mujhe|hai|usmein|usme|us|in|on|ask|type|likho|pucho|puch|search|bolo|send|bhejo|then|phir|start|ki";
        boolean writing = has("likho|type|pucho|puch|ask|bolo|search|script|bhejo|banao|banwao|batao");
        StringBuilder prompt = new StringBuilder();
        boolean started = false;
        for (int i = 0; i < toks.size(); i++) {
            if (i == app) continue;
            String n = at(i);
            if (!started && n.matches(drop)) continue;
            started = true;
            if (prompt.length() > 0) prompt.append(' ');
            prompt.append(toks.get(i).orig);
        }
        String p = prompt.toString()
                .replaceAll("(?i)\\s+(type karo|likho|pucho|likh do|search karo|टाइप करो|लिखो|पूछो)$", "").trim();
        if (!writing || p.isEmpty()) return null;
        return cmd(Cmd.Type.AI_APP).target(at(app)).body(p);
    }

    // ------------------------------------------------------------ single command

    private Cmd single() {
        Cmd c;
        if ((c = messaging()) != null) return c;
        if ((c = writing()) != null) return c;
        if ((c = chat()) != null) return c;
        if ((c = explicitTap()) != null) return c;
        if ((c = phoneCall()) != null) return c;
        if ((c = navigationKeys()) != null) return c;
        if ((c = device()) != null) return c;
        if ((c = info()) != null) return c;
        if ((c = media()) != null) return c;
        if ((c = web()) != null) return c;
        if ((c = screenTap()) != null) return c;
        if ((c = apps()) != null) return c;
        return cmd(Cmd.Type.UNKNOWN).target(raw);
    }

    private Cmd chat() {
        if (is("(?:hello|hi|helo|hellow|namaste|namaskar|hey|sun rahi ho|sun rahe ho|are you there|ho kya)")) return cmd(Cmd.Type.HELLO);
        if (has("(?:kaise|kaisi|kaisa) (?:ho|hain|hai tu)|how are you|kya haal|kya hal")) return cmd(Cmd.Type.HOW_ARE_YOU);
        if (has("(?:tum|aap|tu) kaun|who are you|(?:tumhara|aapka|tera) (?:naam|nam)|your name")) return cmd(Cmd.Type.WHO);
        if (toks.size() <= 5 && has("thanks|thank|thankyou|dhanyavad|shukriya")) return cmd(Cmd.Type.THANKS);
        if (has("joke|jokes|chutkula|chutkule|mazak")) return cmd(Cmd.Type.JOKE);
        if (has("i love you|love you|pyar karta|pyar karti")) return cmd(Cmd.Type.LOVE);
        if (has("udaas|udas|akela|akeli|tension|sad|dukhi|bura lag|bore ho|pareshan hun|pareshan hoon|rona aa")) return cmd(Cmd.Type.SAD);
        if (toks.size() <= 4 && has("good morning|suprabhat|shubh prabhat")) return cmd(Cmd.Type.GOOD_MORNING);
        if (toks.size() <= 4 && has("good night|shubh ratri")) return cmd(Cmd.Type.GOOD_NIGHT);
        if (is("(?:help|madad|meri madad karo|tum kya (?:kya )?kar (?:sakti|sakte) ho|aap kya (?:kya )?kar (?:sakti|sakte) (?:ho|hain)|kya kya kar sakti ho|what can you do|commands(?: batao| dikhao)?)")) {
            return cmd(Cmd.Type.HELP);
        }
        return null;
    }

    private Cmd messaging() {
        boolean wa = has("whatsapp");
        boolean mail = has("email|mail|gmail") && has("bhejo|likho|send|karo");
        boolean sms = has("sms|message|text") && has("bhejo|likho|send|karo|bolo");
        boolean koSend = has("ko") && has("bhejo|likho|bolo") && !has("search|type|youtube|google");
        boolean sendTo = is("send .*(?:to) .+");
        if (!(mail || sms || koSend || sendTo || (wa && has("bhejo|likho|bolo|send|message")))) return null;
        if (has("padho|sunao|summary|dikhao")) return null;

        Cmd.Type type = mail ? Cmd.Type.EMAIL : has("sms|text") ? Cmd.Type.SMS : Cmd.Type.WHATSAPP;
        if (type == Cmd.Type.WHATSAPP && !wa && has("message")) type = Cmd.Type.SMS;
        String noise = "whatsapp|par|pe|mein|ek|sms|message|text|email|mail|gmail|send|a|to|se|karo|bhejo|likho|bolo|mujhe|zara|do|please|kholo|aur|and|kholkar";

        String who = "";
        String body = "";
        int ko = index("ko");
        int verb = index("bhejo|likho|bolo|send|karo|saying|that");
        if (ko >= 0) {
            who = without(0, ko, noise);
            int v = index("bhejo|likho|bolo|send|karo", ko + 1);
            if (v >= 0) {
                int from = v + 1;
                while (at(from).matches("ki|that|kar|do")) from++;
                body = join(from, toks.size());
                if (body.isEmpty()) {
                    // "papa ko main aa raha hoon message bhejo"
                    int to = v;
                    while (to - 1 > ko && at(to - 1).matches("message|sms|whatsapp|likhkar|likh|ka|par|pe|email|mail")) to--;
                    int from2 = ko + 1;
                    while (from2 < to && at(from2).matches("whatsapp|par|pe|ek|message|sms|se|email|mail")) from2++;
                    body = join(from2, to);
                }
            } else {
                int from = ko + 1;
                while (at(from).matches("whatsapp|par|pe|message|sms|ki")) from++;
                body = join(from, toks.size());
            }
        } else {
            int to = index("to");
            if (to >= 0) {
                int end = index("saying|that|ki", to + 1);
                who = without(to + 1, end < 0 ? toks.size() : end, noise);
                if (end >= 0) body = join(end + 1, toks.size());
            } else if (verb >= 0) {
                body = join(verb + 1, toks.size());
            }
        }
        return cmd(type).target(who).body(body);
    }

    private Cmd explicitTap() {
        if (has("pehla|pehli|pehle|first|top") || has("scroll|back|home|recent|recents")) return null;
        if (!is(".+ (?:par|pe|ko|button) (?:click|tap|press)(?: karo)?") && !is(".+ button dabao")) return null;
        String target = without("dabao|click|tap|press|select|karo|par|pe|ko|button|wala|wali|zara|do");
        return target.isEmpty() ? null : cmd(Cmd.Type.TAP).target(target);
    }

    private Cmd writing() {
        // "mere liye ek script likho": ye likhwana hai (AI), shabd type karna nahi
        if (has("script|kavita|poem|story|kahani|letter|essay|nibandh|caption|shayari|article|blog")
                && has("ek|liye|bare|baare|about") && has("likho|banao")) {
            return cmd(Cmd.Type.UNKNOWN).target(raw);
        }
        Matcher m = Pattern.compile("^(?:type|likho)(?: karo)? (.+)$").matcher(s);
        if (m.matches()) {
            int from = toks.size() - m.group(1).split(" ").length;
            return cmd(Cmd.Type.TYPE).body(join(from, toks.size()));
        }
        if (is(".+ (?:type karo|likho|likhkar do)$")) {
            int end = toks.size() - 1;
            if (at(end).equals("karo") || at(end).equals("do")) end--;
            return cmd(Cmd.Type.TYPE).body(join(0, end));
        }
        return null;
    }

    private Cmd phoneCall() {
        boolean call = has("call|dial") || has("phone (?:lagao|karo|milao|mila)|fone (?:lagao|karo)|ko phone|ko fone|phone milao")
                || has("baat karao|baat karwao");
        if (!call || has("silent|lock|volume|band|torch|vibrate|restart")) return null;
        String who = without("call|dial|phone|fone|lagao|karo|milao|mila|laga|do|ko|se|baat|karao|karwao|ek|zara|mujhe|abhi|par|pe|video|whatsapp|please|me|my|up");
        if (has("video|whatsapp")) return cmd(Cmd.Type.UNKNOWN).target(raw);
        return cmd(Cmd.Type.CALL).target(who);
    }

    private Cmd navigationKeys() {
        if (is("(?:go back|(?:back|peeche|piche|wapas|vapas)(?: (?:jao|aao|karo|chalo|dabao|ho jao))?)")) return cmd(Cmd.Type.BACK);
        if (is("(?:go )?(?:to )?(?:home|ghar)(?: screen)?(?: (?:(?:par|pe) )?(?:jao|chalo|aao|kholo|karo|dabao))?")) return cmd(Cmd.Type.HOME);
        if (has("recent apps|recent app|recents|recent dikhao|recent kholo")) return cmd(Cmd.Type.RECENTS);
        if (has("quick settings")) return cmd(Cmd.Type.QUICK_SETTINGS);
        if (has("screenshot|screen shot")) return cmd(Cmd.Type.SCREENSHOT);
        if (has("lock") && has("phone|screen|mobile|lock karo") || is("lock(?: karo)?|screen (?:band|off)(?: karo)?")) return cmd(Cmd.Type.LOCK);
        if (has("scroll|swipe") || is("(?:thoda )?(?:neeche|niche|upar) (?:jao|karo|chalo)")) {
            return cmd(has("upar|up") ? Cmd.Type.SCROLL_UP : Cmd.Type.SCROLL_DOWN);
        }
        if (has("screen") && has("padho|sunao|read") || has("screen par kya|screen pe kya")) return cmd(Cmd.Type.SCREEN_READ);
        if (has("notification|notifications|messages|message")) {
            if (has("padho|sunao|read|summary|aaye|aaya|batao|important|kya")) return cmd(Cmd.Type.NOTIF_READ);
            if (has("notification|notifications")) return cmd(Cmd.Type.NOTIF_PANEL);
        }
        return null;
    }

    private int percent() {
        Matcher m = Pattern.compile("(?<![^ ])(\\d{1,3})%?(?![^ ])").matcher(s);
        if (m.find()) return Math.min(100, Integer.parseInt(m.group(1)));
        if (has("full|poora|pura|max|maximum")) return 100;
        if (has("aadha|aadhi|half")) return 50;
        return -1;
    }

    private boolean off() {
        return has("off|band|bandh|bujhao|bujha|disable|hatao");
    }

    private Cmd device() {
        if (has("torch|flashlight|batti") || (has("light") && has("on|off|jalao|jala|band|chalu|bujhao|karo"))) {
            return cmd(off() ? Cmd.Type.TORCH_OFF : Cmd.Type.TORCH_ON);
        }
        if (has("silent|silence")) {
            return cmd(off() ? Cmd.Type.NORMAL_SOUND : Cmd.Type.SILENT);
        }
        if (has("vibrate|vibration")) return cmd(off() ? Cmd.Type.NORMAL_SOUND : Cmd.Type.VIBRATE);
        if (has("normal mode|ringer on|general mode|ring mode")) return cmd(Cmd.Type.NORMAL_SOUND);
        if (has("dnd|disturb|pareshan mat")) return cmd(off() ? Cmd.Type.DND_OFF : Cmd.Type.DND_ON);
        if (is("unmute(?: karo)?")) return cmd(Cmd.Type.UNMUTE);
        if (is("mute(?: karo)?")) return cmd(Cmd.Type.MUTE);
        boolean up = has("badhao|badha|up|zyada|jyada|tez|increase|unchi|oonchi|high");
        boolean down = has("kam|ghatao|ghata|down|decrease|dheere|dhire|dheemi|dhimi|low|halki");
        if (has("brightness|chamak")) {
            Cmd c;
            int p = percent();
            if (p >= 0 && !up && !down || p >= 0 && has("percent|par|pe|set")) {
                c = cmd(Cmd.Type.BRIGHTNESS_SET);
                c.number = p;
                return c;
            }
            return cmd(down ? Cmd.Type.BRIGHTNESS_DOWN : Cmd.Type.BRIGHTNESS_UP);
        }
        if (has("volume|awaaz|awaz|sound")) {
            if (has("unmute")) return cmd(Cmd.Type.UNMUTE);
            int p = percent();
            if (p >= 0) {
                Cmd c = cmd(Cmd.Type.VOLUME_SET);
                c.number = p;
                return c;
            }
            if (up) return cmd(Cmd.Type.VOLUME_UP);
            if (down) return cmd(Cmd.Type.VOLUME_DOWN);
            if (has("band|mute|off")) return cmd(Cmd.Type.MUTE);
            return cmd(has("chalu|on") ? Cmd.Type.UNMUTE : Cmd.Type.VOLUME_UP);
        }
        if (has("wifi")) return cmd(off() ? Cmd.Type.WIFI_OFF : Cmd.Type.WIFI_ON);
        if (has("bluetooth")) return cmd(off() ? Cmd.Type.BLUETOOTH_OFF : Cmd.Type.BLUETOOTH_ON);
        if (has("hotspot")) return cmd(Cmd.Type.PANEL).target("hotspot");
        if (has("mobile data|data on|data off|data chalu|data band")) return cmd(Cmd.Type.PANEL).target("data");
        if (has("flight mode|airplane mode|aeroplane mode")) return cmd(Cmd.Type.PANEL).target("airplane");
        if (has("location|gps") && has("on|off|chalu|band|settings|kholo")) return cmd(Cmd.Type.PANEL).target("location");
        if (has("display|screen") && has("settings|setting")) return cmd(Cmd.Type.PANEL).target("display");
        return null;
    }

    private Cmd info() {
        if (has("mausam|weather|temperature|tapman|baarish|barish") && !has("search|google|youtube|khojo|dhundo")) {
            String city = without("mausam|weather|temperature|tapman|baarish|barish|aaj|kal|ka|ki|ke|kya|hai|batao|check|karke|karo|mujhe|abhi|in|of|the|me|tell|hoga|hogi|kaisa|kaisi|mein|me|dikhao|how|is|whats|what|dena|do|aur|today|forecast");
            return cmd(Cmd.Type.WEATHER).target(city);
        }
        if (has("battery") && !has("settings|saver")) return cmd(Cmd.Type.BATTERY);
        if (has("storage|memory kitni|space kitni")) return cmd(Cmd.Type.STORAGE);
        if ((has("internet|network") && has("hai|status|check|chal|kaisa|connected"))) return cmd(Cmd.Type.NETWORK);
        if (is("(?:abhi )?(?:kya )?(?:time|samay|waqt|vakt)(?: kya)?(?: (?:hua|ho gaya|ho raha|ho rha))?(?: hai| h)?(?: batao)?")
                || is("(?:abhi )?kitne baj(?:e|ae)?(?: (?:hain|hai|gaye|h))*(?: batao)?")
                || has("what time|the time|time batao|time kya|kya time|samay kya|kya samay")) {
            return cmd(Cmd.Type.TIME);
        }
        if (has("tareekh|tarikh") || is("(?:aaj )?(?:ki )?date.*") || has("aaj (?:kya|kaunsa|konsa|kaun sa|kon sa) din|kaun sa din|kaunsa din|whats the date|todays date|date kya|kya date|din kya hai")) {
            return cmd(Cmd.Type.DATE);
        }
        if (has("(?:scheduled|schedule|sare|saare|mere) (?:task|tasks|kaam)|task (?:dikhao|batao)|tasks (?:dikhao|batao)")
                && !has("hatao|delete|cancel")) {
            return cmd(Cmd.Type.SHOW_TASKS);
        }
        if (has("task|tasks|schedule|reminders") && has("hatao|delete|cancel") && has("sab|sare|saare|all")) {
            return cmd(Cmd.Type.CANCEL_TASKS);
        }
        return null;
    }

    private Cmd media() {
        if (is("(?:next|agla|agle)(?: (?:gaana|gana|song|track|video))?(?: (?:chalao|lagao|bajao|karo|play karo))?|skip(?: (?:song|karo|this song))?")) {
            return cmd(Cmd.Type.MEDIA_NEXT);
        }
        if (is("(?:previous|pichla|pichhla|pichli|last) ?(?:gaana|gana|song|track|video)?(?: (?:chalao|lagao|bajao|karo))?")) {
            return cmd(Cmd.Type.MEDIA_PREVIOUS);
        }
        if (is("pause(?: karo)?|(?:gaana|gana|song|music|video) (?:roko|rok do|band|band karo|pause(?: karo)?|stop(?: karo)?)|(?:pause|stop) (?:the )?(?:music|song|video)")) {
            return cmd(Cmd.Type.MEDIA_PAUSE);
        }
        if (is("(?:play|resume)(?: karo)?|(?:gaana|gana|song|music) (?:chalao|bajao|play(?: karo)?|chalu karo|shuru karo|lagao|sunao)|play (?:the )?(?:music|song)")) {
            return cmd(Cmd.Type.MEDIA_PLAY);
        }
        if (has("selfie|photo|picture") && has("lo|khicho|kheencho|khinch|le|take|click|lena")) return cmd(Cmd.Type.CAMERA);
        if (has("video") && has("banao|record|banana|recording")) return cmd(Cmd.Type.VIDEO_CAMERA);
        return null;
    }

    private static final String SEARCH_EDGES =
            "google|chrome|youtube|browser|net|internet|karo|kar|karke|par|pe|per|mein|me|ke|bare|baare|for|on|in|mujhe|zara|kholo|khol|open|aur|and|chalao|bajao|sunao|lagao|dikhao|play|wala|wali|ko";

    /** from..to ke beech se khoj ke shabd: command shabd kahin se bhi, jodne wale sirf kinaron se hatte hain. */
    private String query(int from, int to, String anywhere, String edges) {
        List<Tok> list = new ArrayList<>();
        for (int i = Math.max(0, from); i < Math.min(to, toks.size()); i++) {
            if (!toks.get(i).n.matches(anywhere)) list.add(toks.get(i));
        }
        while (!list.isEmpty() && list.get(0).n.matches(edges)) list.remove(0);
        while (!list.isEmpty() && list.get(list.size() - 1).n.matches(edges)) list.remove(list.size() - 1);
        StringBuilder b = new StringBuilder();
        for (Tok t : list) {
            if (b.length() > 0) b.append(' ');
            b.append(t.orig);
        }
        return b.toString();
    }

    private Cmd web() {
        for (Tok t : toks) {
            if (t.orig.toLowerCase(Locale.ROOT).matches("(https?://)?[a-z0-9-]+(\\.[a-z0-9-]+)*\\.(com|in|org|net|io|ai|co|app|dev|edu|gov)(/\\S*)?")) {
                return cmd(Cmd.Type.OPEN_URL).target(t.orig);
            }
        }
        if (has("website") && has("meri|my|mera|hamari|apni")) return cmd(Cmd.Type.WEBSITE);

        boolean first = has("pehla|pehli|pehle|first|1st|top");
        if (first && has("result|link|video|website") && has("kholo|open|chalao|dabao|click|karo")
                && !has("search|dhundo|khojo|google")) {
            return cmd(Cmd.Type.TAP_FIRST);
        }
        if (has("rasta|raasta|directions|navigate|navigation") || has("le chalo|le chal|kaise jaun|kaise jayen|kaise pahunche")) {
            String place = without("rasta|raasta|directions|navigate|navigation|le|chalo|chal|kaise|jaun|jayen|pahunche|ka|ke|ki|liye|batao|dikhao|karo|to|me|mujhe|tak|map|maps|google|par|pe|mein|the|take|lagao|start|shuru");
            return cmd(Cmd.Type.NAVIGATE).target(place);
        }
        if (has("maps|map") && has("par|pe|mein|me|search|dhundo|dikhao")) {
            String place = without("maps|map|google|par|pe|mein|me|search|dhundo|dikhao|karo|on|in|kholo|aur");
            if (!place.isEmpty()) return cmd(Cmd.Type.NAVIGATE).target(place);
        }
        if (has("youtube")) {
            String q = query(0, toks.size(), "youtube|search|dhundo|khojo|kholkar", SEARCH_EDGES);
            if (q.isEmpty() || q.matches("(?i)video|videos|वीडियो")) {
                if (!has("search|chalao|bajao|sunao|play")) return null;
                if (q.isEmpty()) return null;
            }
            Cmd c = cmd(Cmd.Type.YOUTUBE).target(q);
            c.number = has("chalao|bajao|sunao|play|lagao") ? 1 : 0;
            return c;
        }
        boolean search = has("search|dhundo|khojo") || is("google (?:karo|par|pe) .+") || is(".+ google karo")
                || (has("chrome|browser|google") && has("par|pe|mein|me") && !has("play|pay|photos|maps|meet|drive"));
        if (search) {
            int app = index("mein|me|par|pe");
            if (app > 0 && !at(app - 1).matches("google|chrome|browser|net|internet") && has("search|dhundo|khojo")) {
                String q = query(app + 1, toks.size(), "search|dhundo|khojo", "karo|kar|karke");
                if (!q.isEmpty() && app <= 3) {
                    return cmd(Cmd.Type.APP_SEARCH).target(without(0, app, FILLER + "|kholo|open|aur")).body(q);
                }
            }
            String q = query(0, toks.size(), "search|dhundo|khojo|kholkar" + (first ? "|pehla|pehli|pehle|first|result|link" : ""),
                    SEARCH_EDGES);
            if (q.isEmpty()) return null;
            return cmd(first ? Cmd.Type.SEARCH_FIRST : Cmd.Type.SEARCH).target(q);
        }
        boolean notSong = has("kahani|story|joke|kavita|khabar|news|shayari|message|notification");
        if (!notSong && (has("bajao") || (has("gaana|gaane|gana|gane|geet|bhajan|song|songs|music") && has("chalao|lagao|play|sunao"))
                || is("play (?!store).+"))) {
            String q = without("bajao|sunao|chalao|lagao|play|karo|mujhe|zara|koi|ek|do|please");
            if (q.isEmpty()) return cmd(Cmd.Type.MEDIA_PLAY);
            Cmd c = cmd(Cmd.Type.PLAY_SONG).target(q);
            c.number = 1;
            return c;
        }
        return null;
    }

    private Cmd screenTap() {
        if (is("(?:bhej do|bhejo|send karo|send|send dabao)")) return cmd(Cmd.Type.TAP).target("send");
        Matcher m = Pattern.compile("^(?:click|tap|press)(?: karo)?(?: on)? (.+)$").matcher(s);
        if (m.matches()) {
            int from = toks.size() - m.group(1).split(" ").length;
            return cmd(Cmd.Type.TAP).target(join(from, toks.size()));
        }
        if (has("dabao|click|tap|press|select") && toks.size() > 1) {
            String target = without("dabao|click|tap|press|select|karo|par|pe|ko|button|wala|wali|zara|do");
            if (!target.isEmpty()) return cmd(Cmd.Type.TAP).target(target);
        }
        return null;
    }

    private Cmd apps() {
        boolean open = has("kholo|khol|kholkar|open|launch|start|chalao|chalu|dikhao|jao");
        if (open) {
            if (has("phone pe|fone pe|phonepe")) return cmd(Cmd.Type.OPEN_APP).target("phone pe");
            String app = without("kholo|khol|kholkar|open|launch|start|chalao|chalu|dikhao|jao|karo|kar|par|pe|mein|" + FILLER);
            if (app.isEmpty()) return null;
            String key = Text.squash(app);
            if (key.equals("camera") || key.equals("kamera")) return cmd(Cmd.Type.CAMERA);
            return cmd(Cmd.Type.OPEN_APP).target(app);
        }
        if (has("band|close|exit") && toks.size() >= 2) {
            String app = without("band|close|exit|karo|kar|" + FILLER);
            if (!app.isEmpty()) return cmd(Cmd.Type.CLOSE_APP).target(app);
        }
        if (is("(?:camera|selfie)")) return cmd(Cmd.Type.CAMERA);
        return null;
    }
}
