package com.myjarvis.app;

import java.util.Locale;
import java.util.regex.Pattern;

/** Kaunsa kaam khatarnak hai, iska faisla code karta hai (AI nahi). Pure Java. */
public final class Safety {
    private Safety() {
    }

    private static final Pattern MONEY_APP = Pattern.compile(
            "bank|upi|paytm|phonepe|paisa|bhim|wallet|netbanking|yono|imobile|\\.sbi|icici|hdfc|axis|kotak|"
                    + "mobikwik|freecharge|dreamplug|razorpay|paypal|\\.pay$|\\.pay\\.|payzapp|groww|zerodha|upstox|angelbroking|binance|coin");
    private static final Pattern SYSTEM = Pattern.compile(
            "com\\.android\\.settings|packageinstaller|permissioncontroller|securitycenter|com\\.miui\\.securitycenter|deviceadmin");
    private static final Pattern MESSAGING = Pattern.compile(
            "whatsapp|telegram|messaging|\\.mms|instagram|facebook|orca|snapchat|signal|\\.gm$|outlook|twitter|x\\.android|linkedin|discord");
    private static final Pattern RISKY = Pattern.compile(
            "(?i)(?<![a-z])(send|pay|buy|order|purchase|checkout|delete|remove|erase|post|share|publish|submit|install|uninstall|"
                    + "confirm|transfer|withdraw|call|allow|grant|agree|accept|subscribe|follow|block|report|reset|format|sign ?out|log ?out)(?![a-z])"
                    + "|भेज|भुगतान|खरीद|ऑर्डर|हटा|मिटा|डिलीट|पोस्ट|शेयर|इंस्टॉल|अनइंस्टॉल|अनुमति|पुष्टि|कॉल|स्वीकार|सबमिट");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)password|passcode|(?<![a-z])(pin|mpin|otp|cvv|cvc)(?![a-z])|card ?number|upi ?pin|पासवर्ड|ओटीपी|पिन");

    public static boolean moneyApp(String pkg) {
        return pkg != null && MONEY_APP.matcher(pkg.toLowerCase(Locale.ROOT)).find();
    }

    public static boolean systemScreen(String pkg) {
        return pkg != null && SYSTEM.matcher(pkg.toLowerCase(Locale.ROOT)).find();
    }

    public static boolean messagingApp(String pkg) {
        return pkg != null && MESSAGING.matcher(pkg.toLowerCase(Locale.ROOT)).find();
    }

    public static boolean riskyLabel(String label) {
        return label != null && RISKY.matcher(Text.nfc(label)).find();
    }

    public static boolean secretField(String hint) {
        return hint != null && SECRET.matcher(Text.nfc(hint)).find();
    }

    /** Lambe ankde (OTP, account, phone number) AI ko bhejne se pehle chhupata hai. */
    public static String redact(String s) {
        return s == null ? "" : s.replaceAll("\\d(?:[ -]?\\d){3,}", "####");
    }

    private static String norm(String answer) {
        return " " + Text.latinAll(Text.nfc(answer).replaceAll("[.,!?।]", " ")).toLowerCase(Locale.ROOT) + " ";
    }

    public static boolean no(String answer) {
        return norm(answer).matches(".* (nahi|nahin|nai|no|nope|mat|cancel|ruko|ruk|rehne|stop|chhodo|chodo|band) .*");
    }

    /** Sirf saaf "haan" ko haan maano. "nahi" ho to kabhi nahi. */
    public static boolean yes(String answer) {
        String a = norm(answer);
        if (no(answer) || a.trim().split(" ").length > 5) return false;
        return a.matches(".* (haan|han|ha|haa|yes|yeah|yep|ok|okay|ji|bilkul|sure|confirm|theek|thik|karo|kardo|kar do|bhejo|bhej do|send) .*");
    }

    /** Wake word: bole gaye text mein assistant ka naam hai? */
    public static boolean wakes(String heard, String name) {
        if (heard == null || name == null) return false;
        String[] words = heard.toLowerCase(Locale.ROOT).replace("[unk]", " ").trim().split("\\s+");
        String wanted = Text.squash(name);
        String bones = Text.skeleton(name);
        if (wanted.isEmpty()) return false;
        for (int i = 0; i < words.length; i++) {
            if (words[i].isEmpty()) continue;
            String[] candidates = {words[i], i + 1 < words.length ? words[i] + words[i + 1] : words[i]};
            for (String w : candidates) {
                if (Text.squash(w).equals(wanted)) return true;
                if (bones.length() >= 3 && Text.skeleton(w).equals(bones)
                        && Math.abs(Text.squash(w).length() - wanted.length()) <= 2) return true;
            }
        }
        return false;
    }
}
