package com.myjarvis.app;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Hindi (Devanagari), Hinglish aur English ko ek jaisa banane wale tools. Pure Java. */
public final class Text {
    private Text() {
    }

    private static final Map<Character, String> CONSONANTS = new HashMap<>();
    private static final Map<Character, String> VOWELS = new HashMap<>();
    private static final Map<Character, String> MATRAS = new HashMap<>();
    private static final Map<String, String> WORDS = new HashMap<>();

    private static void fill(Map<Character, String> map, String chars, String values) {
        String[] v = values.split(" ");
        for (int i = 0; i < chars.length(); i++) map.put(chars.charAt(i), v[i]);
    }

    public static String nfc(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFC);
    }

    static {
        fill(CONSONANTS, "कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह",
                "k kh g gh n ch chh j jh n t th d dh n t th d dh n p f b bh m y r l v sh sh s h");
        fill(VOWELS, "अआइईउऊएऐओऔऑऍऋ", "a aa i ee u oo e ai o au o e ri");
        fill(MATRAS, "ािीुूेैोौॉॅृ", "aa i ee u oo e ai o au o e ri");
        String dictionary =
                "खोलो=kholo खोल=khol खोलिए=kholo खोलें=kholo खोलना=kholo खोलकर=khol करो=karo कर=kar करना=karna करें=karo "
              + "कीजिए=kijiye करिए=karo करके=karke कीजिये=kijiye दो=do देना=dena दीजिए=dijiye बंद=band चालू=chalu "
              + "चलाओ=chalao चला=chala बजाओ=bajao सुनाओ=sunao लगाओ=lagao लगा=laga भेजो=bhejo भेज=bhej भेजें=bhejo "
              + "लिखो=likho लिख=likh लिखें=likho ढूंढो=dhundo ढूँढो=dhundo खोजो=dhundo सर्च=search कॉल=call "
              + "फोन=phone फ़ोन=phone मैसेज=message मेसेज=message संदेश=message व्हाट्सएप=whatsapp व्हाट्सऐप=whatsapp "
              + "वॉट्सऐप=whatsapp वाट्सएप=whatsapp व्हाट्सअप=whatsapp वॉट्सएप=whatsapp यूट्यूब=youtube गूगल=google क्रोम=chrome "
              + "जेमिनी=gemini जैमिनी=gemini इंस्टाग्राम=instagram फेसबुक=facebook टेलीग्राम=telegram स्पॉटिफाई=spotify "
              + "कैमरा=camera गैलरी=gallery सेटिंग=settings सेटिंग्स=settings कैलकुलेटर=calculator मैप=maps मैप्स=maps "
              + "प्ले=play स्टोर=store जीमेल=gmail ईमेल=email टॉर्च=torch लाइट=light बत्ती=batti आवाज=volume आवाज़=volume "
              + "वॉल्यूम=volume बढ़ाओ=badhao बढ़ा=badha कम=kam ज्यादा=zyada ज़्यादा=zyada ब्राइटनेस=brightness रोशनी=brightness "
              + "वाईफाई=wifi वाइफाई=wifi ब्लूटूथ=bluetooth साइलेंट=silent वाइब्रेट=vibrate म्यूट=mute अलार्म=alarm "
              + "टाइमर=timer याद=yaad दिलाना=dilana दिलाओ=dilao दिला=dila रखो=rakho रखना=rakhna उठा=utha उठाना=utha "
              + "जगा=jaga जगाना=jaga बजे=baje बाद=baad मिनट=minute सेकंड=second घंटा=ghanta घंटे=ghante सुबह=subah "
              + "शाम=shaam रात=raat दोपहर=dopahar कल=kal परसों=parso आज=aaj हर=har रोज=roz रोज़=roz दिन=din "
              + "हफ्ते=hafte महीने=mahine समय=time टाइम=time तारीख=tareekh तारीख़=tareekh बैटरी=battery मौसम=mausam "
              + "पीछे=peeche होम=home स्क्रॉल=scroll नीचे=neeche ऊपर=upar दबाओ=dabao क्लिक=click टाइप=type "
              + "गाना=gaana गाने=gaane अगला=agla पिछला=pichla रोको=roko रुको=ruko रुक=ruk बस=bas चुप=chup "
              + "स्क्रीनशॉट=screenshot लॉक=lock नोटिफिकेशन=notification पढ़ो=padho पढ़=padh पढ़कर=padh स्क्रीन=screen "
              + "पहला=pehla पहली=pehli पहले=pehle रिजल्ट=result रिज़ल्ट=result लिंक=link वीडियो=video वेबसाइट=website और=aur फिर=phir "
              + "उसके=uske को=ko पर=par पे=pe में=mein से=se का=ka की=ki के=ke कि=ki मुझे=mujhe मेरा=mera मेरी=meri "
              + "मेरे=mere है=hai हैं=hain क्या=kya कितना=kitna कितनी=kitni कितने=kitne हुआ=hua बताओ=batao बता=bata "
              + "बताना=batana कैसे=kaise कैसी=kaisi कैसा=kaisa हो=ho कौन=kaun तुम=tum आप=aap तुम्हारा=tumhara "
              + "आपका=aapka नाम=naam धन्यवाद=dhanyavad शुक्रिया=shukriya नमस्ते=namaste हाँ=haan हां=haan नहीं=nahi "
              + "ठीक=theek रास्ता=rasta दिखाओ=dikhao जाओ=jao चलो=chalo ले=le भी=bhi तो=to ना=na जी=ji ज़रा=zara "
              + "जरा=zara प्लीज=please प्लीज़=please जार्विस=jarvis ऑरिक्स=aurix हे=hey सुनो=suno तक=tak सारे=saare "
              + "सब=sab काम=kaam टास्क=task शेड्यूल=schedule हटाओ=hatao डिलीट=delete जब=jab तब=tab हेडफोन=headphone "
              + "चार्जर=charger मदद=madad मजाक=joke चुटकुला=chutkula प्यार=pyar उदास=udaas अकेला=akela टेंशन=tension "
              + "शुभ=shubh सुप्रभात=suprabhat रात्रि=ratri वापस=wapas लौटो=wapas रीसेंट=recent क्विक=quick "
              + "हॉटस्पॉट=hotspot डेटा=data लोकेशन=location फ्लाइट=flight मोड=mode ऑन=on ऑफ=off ऑफ़=off ओपन=open "
              + "सेंड=send प्रतिशत=percent परसेंट=percent फोटो=photo सेल्फी=selfie ढाई=dhai डेढ़=derh साढ़े=saade "
              + "सवा=sawa पौने=paune आधा=aadha आधे=aadhe सोमवार=monday मंगलवार=tuesday बुधवार=wednesday "
              + "गुरुवार=thursday शुक्रवार=friday शनिवार=saturday रविवार=sunday इतवार=sunday पूछो=pucho पूछ=puch "
              + "स्टोरेज=storage नेटवर्क=network इंटरनेट=internet वाली=wali वाला=wala स्टॉप=stop कैंसल=cancel "
              + "एक=ek तीन=teen चार=char पांच=paanch पाँच=paanch छह=chhe सात=saat आठ=aath नौ=nau दस=das "
              + "ग्यारह=gyarah बारह=barah पंद्रह=pandrah बीस=bees तीस=tees पैंतालीस=paintalis पचास=pachas "
              + "आत्महत्या=atmahatya खुदकुशी=khudkushi ख़ुदकुशी=khudkushi सुसाइड=suicide मरना=marna मरने=marne मर=mar जाना=jana "
              + "जाऊं=jaun जाऊँ=jaun जाऊंगा=jaunga जाऊंगी=jaungi चाहता=chahta चाहती=chahti जीने=jeene जीना=jeena मन=man "
              + "खत्म=khatam ख़त्म=khatam खुद=khud ख़ुद=khud नुकसान=nuksan ज़िंदगी=zindagi जिंदगी=zindagi सा=sa सी=si लो=lo दूं=doon हूं=hoon हूँ=hoon रहा=raha रही=rahi गया=gaya रहने=rehne मत=mat छोड़ो=chodo चलने=chalne बिल्कुल=bilkul बिलकुल=bilkul";
        for (String pair : dictionary.split("\\s+")) {
            int eq = pair.indexOf('=');
            if (eq > 0) WORDS.put(nfc(pair.substring(0, eq)), pair.substring(eq + 1));
        }
    }

    /** Ek shabd ko Latin akshar mein badalta hai. Latin shabd waise hi (lowercase) lautte hain. */
    public static String latin(String word) {
        String w = nfc(word).toLowerCase(Locale.ROOT);
        String known = WORDS.get(w);
        if (known != null) return known;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c >= '०' && c <= '९') {
                out.append((char) ('0' + (c - '०')));
            } else if (CONSONANTS.containsKey(c)) {
                String base = CONSONANTS.get(c);
                int next = i + 1;
                if (next < w.length() && w.charAt(next) == '़') {
                    if (c == 'ज') base = "z";
                    else if (c == 'ड') base = "r";
                    else if (c == 'ढ') base = "rh";
                    else if (c == 'क') base = "q";
                    next++;
                    i++;
                }
                out.append(base);
                if (next < w.length()) {
                    char n = w.charAt(next);
                    if (!MATRAS.containsKey(n) && n != '्') out.append('a');
                }
            } else if (VOWELS.containsKey(c)) {
                out.append(VOWELS.get(c));
            } else if (MATRAS.containsKey(c)) {
                out.append(MATRAS.get(c));
            } else if (c == 'ं' || c == 'ँ') {
                out.append('n');
            } else if (c == 'ः') {
                out.append('h');
            } else if (c != '्' && c != '़') {
                out.append(c);
            }
        }
        return out.toString();
    }

    public static String latinAll(String s) {
        StringBuilder out = new StringBuilder();
        for (String w : s.trim().split("\\s+")) {
            if (out.length() > 0) out.append(' ');
            out.append(latin(w));
        }
        return out.toString();
    }

    /** "paapaa" aur "papa" ko ek jaisa banata hai. */
    public static String squash(String s) {
        String t = latinAll(s).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\p{L}]", "");
        return t.replace("aa", "a").replace("ee", "i").replace("oo", "u").replace("w", "v")
                .replace("ph", "f").replaceAll("(.)\\1+", "$1");
    }

    /** Sirf vyanjan: alag-alag spelling milane ke liye. */
    public static String skeleton(String s) {
        String t = squash(s).replace("z", "j").replace("q", "k").replace("ck", "k").replace("c", "k")
                .replace("kh", "k").replace("sh", "s");
        if (t.isEmpty()) return t;
        return (t.charAt(0) + t.substring(1).replaceAll("[aeiouy]", "")).replaceAll("^[aeiou]", "")
                .replaceAll("(.)\\1+", "$1");
    }

    /** Naam kitna milta hai: 0 = nahi; 100 = bilkul. App aur contact dono ke liye. */
    public static int match(String spoken, String label) {
        String q = squash(spoken);
        String l = squash(label);
        if (q.isEmpty() || l.isEmpty()) return 0;
        if (q.equals(l)) return 100;
        for (String part : latinAll(label).split("[\\s_\\-]+")) {
            if (squash(part).equals(q)) return 90;
        }
        String qs = skeleton(spoken);
        String ls = skeleton(label);
        if (qs.length() >= 3 && qs.equals(ls)) return 85;
        if (l.startsWith(q) && q.length() >= 3) return 70;
        if (q.length() >= 4 && l.contains(q)) return 60;
        if (qs.length() >= 2 && qs.equals(ls) && Math.abs(q.length() - l.length()) <= 2) return 55;
        if (l.length() >= 4 && q.contains(l)) return 45;
        if (qs.length() >= 4 && ls.startsWith(qs)) return 40;
        return 0;
    }
}
