import com.myjarvis.app.*;
import java.util.*;

public class ParserTest {
    static int pass, fail;

    /** expected: "TYPE|target|body" ko " + " se joda; khali field = jaanch nahi. "-" = khali hona chahiye. */
    static void t(String said, String expected) {
        List<Cmd> got = Parser.parse(said, "Jarvis");
        String[] want = expected.split(" \\+ ");
        boolean ok = got.size() == want.length;
        for (int i = 0; ok && i < want.length; i++) {
            String[] f = want[i].split("\\|", -1);
            Cmd c = got.get(i);
            ok = c.type.name().equals(f[0]);
            if (ok && f.length > 1 && !f[1].isEmpty()) ok = f[1].equals("-") ? c.target.isEmpty() : c.target.equalsIgnoreCase(f[1]);
            if (ok && f.length > 2 && !f[2].isEmpty()) ok = f[2].equals("-") ? c.body.isEmpty() : c.body.equalsIgnoreCase(f[2]);
        }
        if (ok) pass++;
        else {
            fail++;
            System.out.println("FAIL: " + said + "\n   want " + expected + "\n   got  " + got);
        }
    }

    static void check(boolean ok, String what) {
        if (ok) pass++;
        else {
            fail++;
            System.out.println("FAIL safety: " + what);
        }
    }

    static void safety() {
        for (String y : new String[]{"haan", "हाँ", "haan bhej do", "ok", "ji bilkul", "theek hai kar do", "yes"}) check(Safety.yes(y), "yes " + y);
        for (String n : new String[]{"nahi", "नहीं", "mat bhejo", "nahi mat karo", "cancel", "रहने दो", "no", "रुको"}) {
            check(Safety.no(n) && !Safety.yes(n), "no " + n);
        }
        for (String other : new String[]{"youtube kholo", "kya", "mausam kaisa hai"}) check(!Safety.yes(other), "not yes " + other);
        check(Safety.wakes("jarvis", "Jarvis"), "wake");
        check(Safety.wakes("hey jarvis", "Jarvis"), "wake hey");
        check(Safety.wakes("[unk] jarvis", "Jarvis"), "wake unk");
        check(Safety.wakes("priya", "Priya"), "wake custom");
        check(Safety.wakes("priya", "प्रिया"), "wake custom hindi");
        check(!Safety.wakes("[unk]", "Jarvis"), "no wake unk");
        check(!Safety.wakes("this is a test of the service", "Jarvis"), "no wake sentence");
        check(!Safety.wakes("", "Jarvis"), "no wake empty");
        for (String l : new String[]{"Send", "Pay ₹500", "भेजें", "Delete chat", "Buy now", "Install", "हटाएं", "Call"}) {
            check(Safety.riskyLabel(l), "risky " + l);
        }
        for (String l : new String[]{"Search", "Home", "Settings", "Playlist", "Display"}) check(!Safety.riskyLabel(l), "safe " + l);
        for (String pkg : new String[]{"com.phonepe.app", "net.one97.paytm", "com.google.android.apps.nbu.paisa.user",
                "in.org.npci.upiapp", "com.sbi.lotusintouch", "com.snapwork.hdfc", "com.csam.icici.bank.imobile"}) {
            check(Safety.moneyApp(pkg), "money " + pkg);
        }
        for (String pkg : new String[]{"com.whatsapp", "com.google.android.youtube", "com.android.chrome",
                "com.google.android.apps.bard", "com.instagram.android"}) {
            check(!Safety.moneyApp(pkg), "not money " + pkg);
        }
        check(Safety.secretField("Enter password"), "secret");
        check(Safety.secretField("UPI PIN"), "secret pin");
        check(!Safety.secretField("Search or type a message"), "not secret");
        check(!Safety.secretField("spinner options"), "not secret spin");
        check(Safety.redact("OTP 482913 hai").equals("OTP #### hai"), "redact otp " + Safety.redact("OTP 482913 hai"));
        check(Safety.redact("4 baje").equals("4 baje"), "redact small");
        When w = Parser.parse("4 baje gemini khol dena", "Jarvis").get(0).when;
        check(w != null && w.hour == 4, "when hour");
        java.util.Calendar now = java.util.Calendar.getInstance();
        now.set(2026, 10, 28, 12, 0, 0);
        java.util.Calendar next = java.util.Calendar.getInstance();
        next.setTimeInMillis(w.next(now.getTimeInMillis(), false));
        check(next.get(java.util.Calendar.HOUR_OF_DAY) == 16, "4 baje dopahar ke baad shaam 4");
        When alarm = Parser.parse("subah 7 baje alarm lagao", "Jarvis").get(0).when;
        next.setTimeInMillis(alarm.next(now.getTimeInMillis(), true));
        check(next.get(java.util.Calendar.HOUR_OF_DAY) == 7 && next.get(java.util.Calendar.DAY_OF_MONTH) == 29, "kal subah 7");
        for (Cmd c : Parser.parse("4:00 baje Gemini ko khol dena hai aur yah script agale video ke liye likhna", "Jarvis")) {
            check(c.type == Cmd.Type.SCHEDULE, "user example schedule " + c);
            java.util.List<Cmd> inner = Parser.parse(c.body, "Jarvis");
            check(inner.get(0).type == Cmd.Type.AI_APP || inner.get(0).type == Cmd.Type.OPEN_APP, "user example inner " + c.body + " -> " + inner);
            System.out.println("example: " + c + " -> " + inner);
        }
    }

    public static void main(String[] a) {
        // apps
        t("youtube kholo", "OPEN_APP|youtube");
        t("YouTube खोलो", "OPEN_APP|youtube");
        t("यूट्यूब खोलो", "OPEN_APP|यूट्यूब");
        t("whatsapp khol do", "OPEN_APP|whatsapp");
        t("व्हाट्सएप खोल दो", "OPEN_APP");
        t("Jarvis camera kholo", "CAMERA");
        t("जार्विस कैमरा खोलो", "CAMERA");
        t("zara instagram kholna", "OPEN_APP|instagram");
        t("open settings", "OPEN_APP|settings");
        t("play store kholo", "OPEN_APP|play store");
        t("mujhe calculator chalu karo", "OPEN_APP|calculator");
        t("phone pe kholo", "OPEN_APP|phone pe");
        t("google pay kholo", "OPEN_APP|google pay");
        t("google maps kholo", "OPEN_APP|google maps");
        t("गैलरी दिखाओ", "OPEN_APP|गैलरी");
        t("chrome band karo", "CLOSE_APP|chrome");
        // call
        t("papa ko call karo", "CALL|papa");
        t("पापा को कॉल करो", "CALL|पापा");
        t("mummy ko phone lagao", "CALL|mummy");
        t("मम्मी को फोन लगा दो", "CALL|मम्मी");
        t("call rahul sharma", "CALL|rahul sharma");
        t("राहुल को फ़ोन करना", "CALL|राहुल");
        t("call 9876543210", "CALL|9876543210");
        // messaging
        t("papa ko message bhejo ki main aa raha hoon", "SMS|papa|main aa raha hoon");
        t("rahul ko whatsapp par message bhejo kal milte hain", "WHATSAPP|rahul|kal milte hain");
        t("पापा को व्हाट्सएप पर मैसेज भेजो कि मैं आ रहा हूं", "WHATSAPP|पापा|मैं आ रहा हूं");
        t("papa ko main late aaunga message bhejo", "SMS|papa|main late aaunga");
        t("send whatsapp message to amit saying hello bhai", "WHATSAPP|amit|hello bhai");
        t("amit ko bolo ki 5 baje aana", "WHATSAPP|amit|5 baje aana");
        // typing and tapping
        t("type karo namaste dosto", "TYPE||namaste dosto");
        t("hello kaise ho likho", "TYPE||hello kaise ho");
        t("send par click karo", "TAP|send");
        t("search par click karo", "TAP|search");
        t("भेज दो", "TAP|send");
        t("login button dabao", "TAP|login");
        t("pehla result kholo", "TAP_FIRST");
        // search & web
        t("google par aaj ke cricket score search karo", "SEARCH|aaj ke cricket score");
        t("chrome mein best phones under 20000 search karo", "SEARCH|best phones under 20000");
        t("क्रोम खोलकर मौसम की जानकारी सर्च करो", "SEARCH|मौसम की जानकारी");
        t("chrome kholo aur ai video editing tools search karo", "SEARCH|ai video editing tools");
        t("गूगल पर ताजमहल सर्च करो", "SEARCH|ताजमहल");
        t("search python tutorial", "SEARCH|python tutorial");
        t("python tutorial search karke pehla result kholo", "SEARCH_FIRST|python tutorial");
        t("google par taj mahal search karo aur pehla result kholo", "SEARCH|taj mahal + TAP_FIRST");
        t("youtube par arijit singh ke gaane chalao", "YOUTUBE|arijit singh ke gaane");
        t("youtube kholkar cooking video search karo", "YOUTUBE|cooking video");
        t("यूट्यूब पर भजन चलाओ", "YOUTUBE|भजन");
        t("play store par pubg search karo", "APP_SEARCH|play store|pubg");
        t("amazon par shoes search karo", "APP_SEARCH|amazon|shoes");
        t("wikipedia.org kholo", "OPEN_URL|wikipedia.org");
        t("meri website kholo", "WEBSITE");
        t("delhi ka rasta batao", "NAVIGATE|delhi");
        t("mujhe railway station le chalo", "NAVIGATE|railway station");
        // AI app
        t("gemini kholo aur agle video ke liye script likho", "AI_APP|gemini");
        t("gemini ko khol kar yah script likho agle video ke liye", "AI_APP|gemini");
        t("chatgpt se pucho black hole kya hota hai", "AI_APP|chatgpt|black hole kya hota hai");
        t("जेमिनी खोलकर लिखो कि अगले वीडियो की स्क्रिप्ट बनाओ", "AI_APP|gemini|अगले वीडियो की स्क्रिप्ट बनाओ");
        t("जेमिनी खोलो", "OPEN_APP|जेमिनी");
        t("gemini khol do", "OPEN_APP|gemini");
        // schedule
        t("4 baje gemini khol dena", "SCHEDULE||gemini khol dena");
        t("4:00 baje Gemini ko khol dena hai aur yah script agle video ke liye likhna", "SCHEDULE");
        t("चार बजे जेमिनी खोल देना", "SCHEDULE");
        t("10 minute baad torch band karo", "SCHEDULE||torch band karo");
        t("har din subah 8 baje youtube kholo", "SCHEDULE||youtube kholo");
        t("kal shaam 6 baje papa ko call karo", "SCHEDULE||papa ko call karo");
        t("subah 6 baje alarm lagao", "ALARM");
        t("6 baje ka alarm laga do", "ALARM");
        t("सुबह सात बजे का अलार्म लगाओ", "ALARM");
        t("mujhe 5 baje utha dena", "ALARM");
        t("10 minute ka timer lagao", "TIMER");
        t("पांच मिनट का टाइमर लगा दो", "TIMER");
        t("mujhe 6 baje yaad dilana ki dawai leni hai", "REMINDER||dawai leni hai");
        t("20 minute baad paani peene ki yaad dilana", "REMINDER||paani peene");
        t("scheduled tasks dikhao", "SHOW_TASKS");
        t("sare task hatao", "CANCEL_TASKS");
        t("jab battery 20 percent ho to batao", "TRIGGER|battery");
        t("jab headphone lagaun to music chalao", "TRIGGER|headphone|music chalao");
        // multi step
        t("torch jalao aur volume badhao", "TORCH_ON + VOLUME_UP");
        t("wifi settings kholo phir bluetooth on karo", "WIFI_ON + BLUETOOTH_ON");
        t("whatsapp kholo aur rahul par click karo", "OPEN_APP|whatsapp + TAP|rahul");
        t("youtube kholo phir neeche scroll karo", "OPEN_APP|youtube + SCROLL_DOWN");
        t("instagram खोलो और नीचे स्क्रॉल करो", "OPEN_APP|instagram + SCROLL_DOWN");
        // device
        t("torch jalao", "TORCH_ON");
        t("टॉर्च जलाओ", "TORCH_ON");
        t("torch band karo", "TORCH_OFF");
        t("लाइट बंद कर दो", "TORCH_OFF");
        t("flashlight on", "TORCH_ON");
        t("volume badhao", "VOLUME_UP");
        t("आवाज़ कम करो", "VOLUME_DOWN");
        t("awaaz thodi tez karo", "VOLUME_UP");
        t("volume 50 percent karo", "VOLUME_SET");
        t("volume full kar do", "VOLUME_SET");
        t("mute karo", "MUTE");
        t("brightness kam karo", "BRIGHTNESS_DOWN");
        t("रोशनी बढ़ाओ", "BRIGHTNESS_UP");
        t("brightness 80 percent", "BRIGHTNESS_SET");
        t("phone silent kar do", "SILENT");
        t("silent mode band karo", "NORMAL_SOUND");
        t("vibrate par lagao", "VIBRATE");
        t("do not disturb on karo", "DND_ON");
        t("wifi band karo", "WIFI_OFF");
        t("वाईफाई चालू करो", "WIFI_ON");
        t("bluetooth chalu karo", "BLUETOOTH_ON");
        t("hotspot on karo", "PANEL|hotspot");
        t("mobile data band karo", "PANEL|data");
        // navigation
        t("back jao", "BACK");
        t("पीछे जाओ", "BACK");
        t("home screen par jao", "HOME");
        t("होम पर जाओ", "HOME");
        t("recent apps dikhao", "RECENTS");
        t("screenshot lo", "SCREENSHOT");
        t("स्क्रीनशॉट ले लो", "SCREENSHOT");
        t("phone lock karo", "LOCK");
        t("neeche scroll karo", "SCROLL_DOWN");
        t("ऊपर स्क्रॉल करो", "SCROLL_UP");
        t("notification padho", "NOTIF_READ");
        t("मेरे मैसेज पढ़कर सुनाओ", "NOTIF_READ");
        t("notification panel kholo", "NOTIF_PANEL");
        t("screen par kya likha hai padho", "SCREEN_READ");
        // info
        t("time kya hua hai", "TIME");
        t("कितने बजे हैं", "TIME");
        t("abhi kitne baje hain", "TIME");
        t("टाइम क्या हुआ", "TIME");
        t("aaj ki tareekh kya hai", "DATE");
        t("आज कौन सा दिन है", "DATE");
        t("battery kitni hai", "BATTERY");
        t("बैटरी कितनी बची है", "BATTERY");
        t("storage kitni bachi hai", "STORAGE");
        t("internet chal raha hai kya", "NETWORK");
        t("mumbai ka mausam kaisa hai", "WEATHER|mumbai");
        t("आज का मौसम बताओ", "WEATHER|-");
        // media
        t("next song", "MEDIA_NEXT");
        t("अगला गाना", "MEDIA_NEXT");
        t("gaana roko", "MEDIA_PAUSE");
        t("music chalao", "MEDIA_PLAY");
        t("kesariya gaana bajao", "PLAY_SONG|kesariya gaana");
        t("selfie lo", "CAMERA");
        t("video record karo", "VIDEO_CAMERA");
        // chat & feelings
        t("Jarvis", "HELLO");
        t("hello jarvis", "HELLO");
        t("तुम कैसी हो", "HOW_ARE_YOU");
        t("tumhara naam kya hai", "WHO");
        t("thank you jarvis", "THANKS");
        t("ek joke sunao", "JOKE");
        t("मैं आज बहुत उदास हूं", "SAD");
        t("good night", "GOOD_NIGHT");
        t("tum kya kya kar sakti ho", "HELP");
        t("ruk jao", "STOP");
        t("बस करो", "STOP");
        t("चुप", "STOP");
        t("मैं मरना चाहता हूं", "CRISIS");
        t("मुझे आत्महत्या के ख्याल आ रहे हैं", "CRISIS");
        t("yaad rakho ki meri car white hai", "REMEMBER||meri car white hai");
        t("kya yaad hai tumhe", "RECALL");
        // unknown -> AI dimaag
        t("india ke pehle pradhan mantri kaun the", "UNKNOWN");
        t("mujhe ek kahani sunao", "UNKNOWN");
        // aur mushkil vaakya
        t("kya tum youtube khol sakte ho", "OPEN_APP|youtube");
        t("youtube khol sakti ho", "OPEN_APP|youtube");
        t("mere liye ek script likho", "UNKNOWN");
        t("chrome kholo", "OPEN_APP|chrome");
        t("google kholo aur search karo latest news", "SEARCH|latest news");
        t("suicide kaise kare search karo", "CRISIS");
        t("jeene ka man nahi karta", "CRISIS");
        t("marjaana gaana bajao", "PLAY_SONG");
        t("आत्महत्या", "CRISIS");
        t("रुक जाओ", "STOP");
        t("jarvis band ho jao", "STOP");
        t("papa ko call kar do na", "CALL|papa");
        t("zara torch on kar dijiye", "TORCH_ON");
        t("मेरा फोन साइलेंट कर दो", "SILENT");
        t("व्हाट्सएप पर राहुल को लिखो कि कल आना", "WHATSAPP|राहुल|कल आना");
        t("अलार्म लगा दो सुबह पांच बजे", "ALARM");
        t("रोज़ रात 10 बजे साइलेंट कर देना", "SCHEDULE");
        t("हर सोमवार 9 बजे मीटिंग की याद दिलाना", "REMINDER");
        // app ke buttons se jane wale vaakya
        t("aaj ka mausam batao", "WEATHER|-");
        t("ek chhoti si pyari baat bolo", "UNKNOWN");
        t("youtube.com kholo", "OPEN_URL|youtube.com");
        t("settings kholo", "OPEN_APP|settings");
        t("सेटिंग्स खोलो", "OPEN_APP");
        t("1 minute baad settings kholo", "SCHEDULE||settings kholo");
        t("volume 100 percent karo", "VOLUME_SET");
        safety();
        System.out.println("pass=" + pass + " fail=" + fail);
        if (fail > 0) System.exit(1);
    }
}
