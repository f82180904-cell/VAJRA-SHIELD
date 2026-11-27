package com.myjarvis.app;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bole gaye text ko command mein badalta hai (Hinglish, English, thodi Devanagari).
 * Isme koi Android code nahi hai. Naya command jodna ho to yahin se shuru karein.
 */
public final class CommandParser {

    public enum Type {
        STOP, HELLO, HELP, TIME, DATE, BATTERY,
        OPEN_APP, CAMERA, SETTINGS, WIFI_SETTINGS, BLUETOOTH_SETTINGS,
        CALL, WHATSAPP, SMS, SEARCH, YOUTUBE, NAVIGATE,
        TORCH_ON, TORCH_OFF, VOLUME_UP, VOLUME_DOWN, MUTE, UNMUTE,
        ALARM, SHOW_ALARMS, TIMER,
        MEDIA_PLAY, MEDIA_PAUSE, MEDIA_NEXT, MEDIA_PREVIOUS,
        BACK, HOME, RECENTS, NOTIFICATIONS, QUICK_SETTINGS, LOCK, SCREENSHOT,
        SCROLL_DOWN, SCROLL_UP, CLICK, TYPE,
        UNKNOWN
    }

    public static final class Command {
        public final Type type;
        public String target = "";   // app, contact, search ya button ka naam
        public String message = "";  // message ya type karne wala text
        public int hour = -1;
        public int minute = 0;
        public int seconds = 0;

        Command(Type type) {
            this.type = type;
        }
    }

    private static final Map<String, String> WORDS = new HashMap<>();

    private static void map(String from, String to) {
        WORDS.put(Normalizer.normalize(from, Normalizer.Form.NFC), to);
    }

    static {
        String[] pairs = (
                "खोलो kholo खोलें kholo खोलिए kholo खोल khol दो do करो karo कर kar को ko पर par पे pe में mein "
              + "का ka के ke की ki लिए liye कॉल call फोन phone फ़ोन phone लगाओ lagao मिलाओ milao "
              + "मैसेज message मेसेज message लिखो likho भेजो bhejo व्हाट्सएप whatsapp व्हाट्सऐप whatsapp "
              + "वॉट्सऐप whatsapp यूट्यूब youtube गूगल google टॉर्च torch चालू chalu बंद band चलाओ chalao "
              + "बजाओ bajao सुनाओ sunao गाना gaana गाने gaane अगला agla पिछला pichla रोको roko आवाज awaaz "
              + "आवाज़ awaaz वॉल्यूम volume बढ़ाओ badhao कम kam टाइम time समय time क्या kya हुआ hua है hai "
              + "कितने kitne कितनी kitni बजे baje तारीख tareekh आज aaj बैटरी battery अलार्म alarm टाइमर timer "
              + "मिनट minute सेकंड second घंटा ghanta घंटे ghante सुबह subah शाम shaam रात raat दोपहर dopahar "
              + "पीछे peeche जाओ jao होम home स्क्रीनशॉट screenshot लो lo नोटिफिकेशन notification "
              + "दिखाओ dikhao स्क्रॉल scroll नीचे neeche ऊपर upar लॉक lock स्क्रीन screen दबाओ dabao "
              + "क्लिक click टाइप type सर्च search रास्ता rasta बताओ batao कैमरा camera सेटिंग settings "
              + "सेटिंग्स settings वाईफाई wifi ब्लूटूथ bluetooth म्यूट mute बस bas रुको ruko जार्विस jarvis"
        ).split(" ");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map(pairs[i], pairs[i + 1]);
        }
        map("kardo", "karo");
        map("kariye", "karo");
        map("kijiye", "karo");
        map("kholiye", "kholo");
        map("kholdo", "kholo");
        map("lagado", "lagao");
    }

    private final String[] original;
    private final String norm;

    private CommandParser(String[] original, String norm) {
        this.original = original;
        this.norm = norm;
    }

    public static Command parse(String spoken) {
        String s = Normalizer.normalize(spoken == null ? "" : spoken, Normalizer.Form.NFC);
        for (char d = '०'; d <= '९'; d++) {
            s = s.replace(d, (char) ('0' + (d - '०')));
        }
        s = s.replaceAll("(?i)\\ba\\.m\\.?", "am").replaceAll("(?i)\\bp\\.m\\.?", "pm");
        s = s.replaceAll("(?i)(\\d)(am|pm)\\b", "$1 $2");
        s = s.replaceAll("(?i)what['’]?s ?app", "whatsapp");
        s = s.replaceAll("(?i)you tube", "youtube");
        s = s.replaceAll("(?i)flash light", "flashlight");
        s = s.replaceAll("(?i)wi[- ]fi", "wifi");
        s = s.replaceAll("['’\"“”]", "");
        s = s.replaceAll("[,!?।]", " ");
        s = s.replaceAll("(?<!\\d)[.:]|[.:](?!\\d)", " ");

        List<String> tokens = new ArrayList<>();
        for (String t : s.trim().split("\\s+")) {
            if (!t.isEmpty()) tokens.add(t);
        }
        List<String> wake = Arrays.asList("hey", "ok", "okay", "jarvis", "please", "zara");
        while (!tokens.isEmpty() && wake.contains(normalizeWord(tokens.get(0)))) tokens.remove(0);
        while (!tokens.isEmpty() && normalizeWord(tokens.get(tokens.size() - 1)).equals("jarvis")) {
            tokens.remove(tokens.size() - 1);
        }

        StringBuilder joined = new StringBuilder();
        for (String t : tokens) {
            if (joined.length() > 0) joined.append(' ');
            joined.append(normalizeWord(t));
        }
        return new CommandParser(tokens.toArray(new String[0]), joined.toString()).run();
    }

    private static String normalizeWord(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        String mapped = WORDS.get(lower);
        return mapped != null ? mapped : lower;
    }

    // ---------- helpers ----------

    private Matcher full(String regex) {
        Matcher m = Pattern.compile(regex).matcher(norm);
        return m.matches() ? m : null;
    }

    private boolean is(String regex) {
        return full(regex) != null;
    }

    /** Poore shabd ke roop mein maujood hai ya nahi. */
    private boolean has(String words) {
        return Pattern.compile("(?:^| )(?:" + words + ")(?= |$)").matcher(norm).find();
    }

    /** Group ka asli (jaisa bola gaya) text. */
    private String orig(Matcher m, int group) {
        int from = spaces(norm.substring(0, m.start(group)));
        int to = from + spaces(m.group(group));
        return String.join(" ", Arrays.copyOfRange(original, from, to + 1));
    }

    private static int spaces(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ' ') n++;
        }
        return n;
    }

    private static Command cmd(Type type) {
        return new Command(type);
    }

    private static Command cmd(Type type, String target) {
        Command c = new Command(type);
        c.target = target.trim();
        return c;
    }

    private Command firstTarget(Type type, String... regexes) {
        for (String r : regexes) {
            Matcher m = full(r);
            if (m != null) return cmd(type, orig(m, 1));
        }
        return null;
    }

    // ---------- main logic (order zaroori hai) ----------

    private Command run() {
        if (norm.isEmpty() || is("(?:hello|hi|namaste|kaise ho|kya haal hai)")) return cmd(Type.HELLO);
        if (is("(?:bas|ruko|stop|cancel|kuch nahi|kuch nahin|rehne do|chhodo|chodo)")) return cmd(Type.STOP);
        if (is("(?:help|madad|tum kya kar sakte ho|kya kya kar sakte ho|commands(?: batao| dikhao)?|what can you do)")) {
            return cmd(Type.HELP);
        }

        // 1. Jin commands mein khula text hota hai, wo sabse pehle
        Command c = messaging();
        if (c != null) return c;

        Matcher m = full("(?:type|likho)(?: karo)? (.+)");
        if (m == null) m = full("(.+) (?:type karo|likh do)");
        if (m != null) {
            Command t = cmd(Type.TYPE);
            t.message = orig(m, 1);
            return t;
        }

        // "search par click karo" jaisi baat search nahi, button dabana hai
        m = full("(.+?) (?:(?:par|pe|ko) )?(?:click karo|click kar do|dabao|daba do|tap karo)");
        if (m != null && !m.group(1).matches("back|peeche|piche|wapas|vapas|home")) {
            return cmd(Type.CLICK, orig(m, 1));
        }

        c = firstTarget(Type.YOUTUBE,
                "youtube (?:par|pe|mein|me) (?:search karo )?(.+?)(?: (?:chalao|chala do|search karo|dikhao|bajao|lagao|play karo|dhundo))?",
                "(.+?) youtube (?:par|pe|mein|me) (?:chalao|chala do|dikhao|bajao|search karo|lagao|play karo|dhundo)",
                "(?:search youtube for|youtube search) (.+)",
                "play (.+) on youtube");
        if (c != null) return c;

        c = firstTarget(Type.NAVIGATE,
                "(?:navigate to|navigate|directions to|take me to) (.+)",
                "(.+?) (?:ka|ke liye) (?:rasta|raasta) (?:batao|dikhao)",
                "(?:mujhe )?(.+?) (?:le chalo|le chal)",
                "(?:google )?maps? (?:par|pe|mein) (.+?)(?: (?:dikhao|search karo|dhundo))?");
        if (c != null) return c;

        c = firstTarget(Type.SEARCH,
                "google (?:karo|par|pe) (.+?)(?: (?:search karo|dhundo))?",
                "(?:google search|search)(?: for| karo)? (.+)",
                "(.+?) (?:search karo|google karo|search kar do|dhundo|dhoondo|khojo)");
        if (c != null) return c;

        // 2. Phone ke system commands
        c = system();
        if (c != null) return c;

        c = call();
        if (c != null) return c;

        c = device();
        if (c != null) return c;

        // 3. Screen par kuch dabana
        if (is("(?:bhej do|bhejo|send karo|send)")) return cmd(Type.CLICK, "send");
        c = firstTarget(Type.CLICK,
                "(?:click|tap|press)(?: karo)?(?: on)? (.+)",
                "(.+?) (?:(?:par|pe|ko) )?(?:click karo|click kar do|click|dabao|daba do|tap karo|tap|press karo|select karo)");
        if (c != null) return c;

        // 4. Gaana naam lekar
        c = firstTarget(Type.YOUTUBE,
                "play (?!store(?: |$))(.+)",
                "(.+?) (?:bajao|baja do|sunao|suna do)",
                "(.*(?:gaana|gaane|gana|gane|geet|bhajan|song|songs).*?) (?:chalao|chala do|lagao|laga do)");
        if (c != null) return c;

        // 5. App kholna
        m = full("(?:open|launch|start) (.+?)(?: app)?");
        if (m == null) {
            m = full("(.+?)(?: app)? (?:kholo|khol do|khol|open karo|open kar do|open|chalu karo|chalu kar do|chalao|chala do|start karo)");
        }
        if (m != null) {
            String app = m.group(1);
            if (app.equals("camera")) return cmd(Type.CAMERA);
            if (app.equals("settings") || app.equals("setting")) return cmd(Type.SETTINGS);
            return cmd(Type.OPEN_APP, app);
        }

        return cmd(Type.UNKNOWN, String.join(" ", original));
    }

    private Command messaging() {
        String send = "(?:likho|likh do|bhejo|bhej do|karo|kar do|bolo|bol do)";
        String[] whatsapp = {
                "whatsapp (?:(?:par|pe) )?(.+?) ko (?:(?:message|msg) )?" + send + "(?: ki)? (.+)",
                "(.+?) ko whatsapp (?:(?:par|pe) )?(?:(?:message|msg) )?" + send + "(?: ki)? (.+)",
                "(?:send (?:a )?)?whatsapp (?:message )?to (.+?) (?:saying|that) (.+)"
        };
        String[] sms = {
                "(.+?) ko (?:sms|message|msg|text) " + send + "(?: ki)? (.+)",
                "(?:send (?:a )?)?(?:sms|text|message) to (.+?) (?:saying|that) (.+)"
        };
        for (String r : whatsapp) {
            Matcher m = full(r);
            if (m != null) return message(Type.WHATSAPP, m);
        }
        for (String r : sms) {
            Matcher m = full(r);
            if (m != null) return message(Type.SMS, m);
        }
        return null;
    }

    private Command message(Type type, Matcher m) {
        Command c = cmd(type, orig(m, 1));
        c.message = orig(m, 2);
        return c;
    }

    private Command system() {
        if (is("(?:go back|(?:back|peeche|piche|wapas|vapas)(?: (?:jao|aao|karo|chalo|dabao))?)")) return cmd(Type.BACK);
        if (is("(?:go )?(?:to )?home(?: screen)?(?: (?:(?:par|pe) )?(?:jao|chalo|aao|kholo|karo|dabao))?")) return cmd(Type.HOME);
        if (is("(?:show )?recents?(?: apps?)?(?: (?:dikhao|kholo|open karo))?")) return cmd(Type.RECENTS);
        if (is("(?:show |open )?notifications?(?: (?:panel|bar))?(?: (?:dikhao|kholo|open karo|check karo|batao))?")) {
            return cmd(Type.NOTIFICATIONS);
        }
        if (has("quick settings")) return cmd(Type.QUICK_SETTINGS);
        if (is("(?:(?:phone|screen|mobile) )?lock(?: (?:karo|kar do|phone|screen|the phone|the screen|my phone))?")
                || is("screen (?:band|off)(?: karo| kar do)?")) {
            return cmd(Type.LOCK);
        }
        if (has("screenshot")) return cmd(Type.SCREENSHOT);
        if (has("scroll|swipe") || is("(?:neeche|niche|upar) (?:jao|karo|chalo)")) {
            return cmd(has("upar|up") ? Type.SCROLL_UP : Type.SCROLL_DOWN);
        }
        return null;
    }

    private Command call() {
        String[] patterns = {
                "(.+?) ko (?:call|phone|fone) (?:karo|lagao|laga do|laga|kar do|milao|mila do)",
                "(.+?) ko (?:call|phone)",
                "(?:call|phone|fone) (?:karo|lagao|laga do|milao) (.+?)(?: ko)?",
                "(?:call|dial) (.+?)(?: ko)?(?: karo| lagao)?",
                "(.+?) (?:call|phone) (?:karo|lagao|laga do)"
        };
        for (String r : patterns) {
            Matcher m = full(r);
            if (m == null) continue;
            if (m.group(1).equals("karo") || m.group(1).equals("lagao")) return null;
            // WhatsApp ya video call abhi nahi aati; galti se normal call na lag jaye
            if (has("whatsapp|video")) return cmd(Type.UNKNOWN, String.join(" ", original));
            return cmd(Type.CALL, orig(m, 1));
        }
        return null;
    }

    private Command device() {
        if (has("torch|flashlight|batti") || is("light (?:on|off|jalao|band karo|chalu karo|bujhao)")) {
            return cmd(has("off|band|bandh|bujha|bujhao") ? Type.TORCH_OFF : Type.TORCH_ON);
        }
        if (is("unmute(?: karo| kar do)?")) return cmd(Type.UNMUTE);
        if (is("mute(?: karo| kar do)?")) return cmd(Type.MUTE);
        if (has("volume|awaaz|awaz|sound")) {
            if (has("unmute")) return cmd(Type.UNMUTE);
            if (has("badha|badhao|up|zyada|jyada|tez|increase|full")) return cmd(Type.VOLUME_UP);
            if (has("kam|ghata|ghatao|down|decrease|dheere|dheemi|dhimi|low")) return cmd(Type.VOLUME_DOWN);
            if (has("band|mute|off")) return cmd(Type.MUTE);
            if (has("chalu|on")) return cmd(Type.UNMUTE);
        }
        if (has("timer") || (has("alarm") && has("baad") && has("minute|minutes|ghante|ghanta"))) return timer();
        if (has("alarm|alarms")) return alarm();

        if (is("(?:abhi )?(?:kya )?(?:time|waqt)(?: kya)?(?: (?:hua|ho gaya|ho raha|ho rha))?(?: (?:hai|h))?")
                || is("(?:abhi )?kitne baje(?: (?:hain|hai|h))?")
                || is("(?:what(?: is)? the time(?: now)?|what time is it|whats the time|time batao)")) {
            return cmd(Type.TIME);
        }
        if (is("(?:aaj )?(?:ki )?(?:date|tareekh|tarikh)(?: kya)?(?: (?:hai|h))?(?: batao)?")
                || is("aaj (?:kya|kaunsa|konsa) (?:date|tareekh|din)(?: (?:hai|h))?")
                || is("(?:what(?: is)?|whats)(?: the| todays)? date(?: today)?")) {
            return cmd(Type.DATE);
        }
        if (has("battery") && !has("settings|saver")) return cmd(Type.BATTERY);

        if (has("wifi") && has("on|off|band|chalu|settings|setting|kholo|open")) return cmd(Type.WIFI_SETTINGS);
        if (has("bluetooth") && has("on|off|band|chalu|settings|setting|kholo|open")) return cmd(Type.BLUETOOTH_SETTINGS);
        if (is("(?:camera|photo lo|selfie lo|photo khicho|photo kheencho)")) return cmd(Type.CAMERA);

        if (is("(?:next|agla|agle)(?: (?:gaana|gana|song|track|video))?(?: (?:chalao|lagao|bajao|karo|play karo))?")
                || is("skip(?: (?:song|karo|this song))?")) {
            return cmd(Type.MEDIA_NEXT);
        }
        if (is("previous")
                || is("(?:previous|pichla|pichhla|last) (?:gaana|gana|song|track|video)(?: (?:chalao|lagao|bajao|karo))?")) {
            return cmd(Type.MEDIA_PREVIOUS);
        }
        if (is("pause(?: karo)?")
                || is("(?:gaana|gana|song|music|video) (?:roko|rok do|band karo|band kar do|pause(?: karo)?)")
                || is("(?:pause|stop) (?:the )?(?:music|song|video)")) {
            return cmd(Type.MEDIA_PAUSE);
        }
        if (is("(?:play|resume)")
                || is("(?:gaana|gana|song|music) (?:chalao|chala do|bajao|play(?: karo)?|shuru karo|lagao)")
                || is("play (?:the )?(?:music|song|video)")) {
            return cmd(Type.MEDIA_PLAY);
        }
        return null;
    }

    private static String numberWords(String text) {
        String[] names = {"ek", "do", "teen", "char", "paanch", "chhe", "saat", "aath", "nau", "das", "gyarah", "barah"};
        String[] english = {"one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};
        String next = "(?= (?:baje|minute|minutes|min|second|seconds|ghanta|ghante|hour|hours)(?: |$))";
        String out = text;
        for (int i = 0; i < names.length; i++) {
            out = out.replaceAll("(?<![^ ])(?:" + names[i] + "|" + english[i] + ")" + next, String.valueOf(i + 1));
        }
        return out;
    }

    private Command timer() {
        Command c = cmd(Type.TIMER);
        String text = numberWords(norm);
        Matcher m = Pattern.compile("(\\d{1,4}) (second|seconds|sec|minute|minutes|min|ghanta|ghante|hour|hours)(?= |$)")
                .matcher(text);
        while (m.find()) {
            int value = Integer.parseInt(m.group(1));
            String unit = m.group(2);
            if (unit.startsWith("s")) c.seconds += value;
            else if (unit.startsWith("m")) c.seconds += value * 60;
            else c.seconds += value * 3600;
        }
        if (c.seconds == 0 && has("aadha ghanta|aadhe ghante|half an hour")) c.seconds = 1800;
        return c;
    }

    private Command alarm() {
        if (has("band|hatao|cancel|delete|dikhao|show")) return cmd(Type.SHOW_ALARMS);
        Command c = cmd(Type.ALARM);
        String text = numberWords(norm);
        int hour = -1;
        int minute = 0;
        Matcher m;
        if ((m = find(text, "(\\d{1,2})[:.](\\d{2})")) != null) {
            hour = Integer.parseInt(m.group(1));
            minute = Integer.parseInt(m.group(2));
        } else if ((m = find(text, "(?:saade|sade|sadhe) (\\d{1,2})")) != null) {
            hour = Integer.parseInt(m.group(1));
            minute = 30;
        } else if ((m = find(text, "sawa (\\d{1,2})")) != null) {
            hour = Integer.parseInt(m.group(1));
            minute = 15;
        } else if ((m = find(text, "paune (\\d{1,2})")) != null) {
            hour = Integer.parseInt(m.group(1)) - 1;
            if (hour == 0) hour = 12;
            minute = 45;
        } else if ((m = find(text, "(\\d{1,2}) (\\d{2})")) != null) {
            hour = Integer.parseInt(m.group(1));
            minute = Integer.parseInt(m.group(2));
        } else if ((m = find(text, "(\\d{1,2})")) != null) {
            hour = Integer.parseInt(m.group(1));
        }
        if (hour < 0 || hour > 23 || minute > 59) return c;

        if (has("raat|night")) {
            if (hour == 12) hour = 0;
            else if (hour >= 6 && hour < 12) hour += 12;
        } else if (has("dopahar|afternoon")) {
            if (hour < 10) hour += 12;
        } else if (has("pm|shaam|sham|evening")) {
            if (hour < 12) hour += 12;
        } else if (has("am|subah|savere|morning")) {
            if (hour == 12) hour = 0;
        }
        c.hour = hour;
        c.minute = minute;
        return c;
    }

    private static Matcher find(String text, String regex) {
        Matcher m = Pattern.compile("(?<![^ ])" + regex + "(?![^ ])").matcher(text);
        return m.find() ? m : null;
    }

    // ---------- chhote tools ----------

    /** App ka naam kitna milta hai: 0 = nahi, zyada = behtar. */
    public static int matchScore(String query, String label) {
        String q = squash(query);
        String l = squash(label);
        if (q.isEmpty() || l.isEmpty()) return 0;
        if (q.equals(l)) return 100;
        if (l.startsWith(q)) return 80;
        if (q.length() >= 3 && l.contains(q)) return 60;
        if (l.length() >= 4 && q.contains(l)) return 40;
        return 0;
    }

    private static String squash(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]", "");
    }

    /** wa.me link ke liye number. 10 digit ho to India (91) maan leta hai. */
    public static String whatsappNumber(String raw) {
        boolean plus = raw.trim().startsWith("+");
        String d = raw.replaceAll("\\D", "");
        if (plus) return d;
        if (d.startsWith("00")) return d.substring(2);
        if (d.length() == 11 && d.startsWith("0")) return "91" + d.substring(1);
        if (d.length() == 10) return "91" + d;
        return d;
    }
}
