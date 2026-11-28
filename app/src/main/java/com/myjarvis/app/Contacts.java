package com.myjarvis.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Contact dhoondhna: Hindi/Hinglish naam aur "papa/dad", "mummy/maa" jaise rishte. */
final class Contacts {
    private Contacts() {
    }

    static final class Found {
        final Map<String, String> matches = new LinkedHashMap<>();   // naam -> number
        String error;
    }

    private static final String[] FAMILY = {
            "mummy|mammi|mami ji|maa|ma|mom|mother|amma|ammi|mumma|mummy ji",
            "papa|paapa|dad|daddy|father|pitaji|abbu|papa ji|pappa",
            "bhai|bhaiya|bro|brother|bhaiyya",
            "didi|di|sister|sis|behen|behan",
    };

    private static int familyOf(String name) {
        String n = Text.squash(name);
        for (int i = 0; i < FAMILY.length; i++) {
            for (String alias : FAMILY[i].split("\\|")) {
                if (Text.squash(alias).equals(n)) return i;
            }
        }
        return -1;
    }

    static Found find(Context c, String spoken) {
        Found result = new Found();
        String digits = spoken.replaceAll("[\\s\\-()]", "");
        if (digits.matches("\\+?\\d{3,15}")) {
            result.matches.put(digits, digits);
            return result;
        }
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            result.error = "इसके लिए Contacts की अनुमति चाहिए। Settings में Permissions खोलिए।";
            return result;
        }
        int family = familyOf(spoken);
        int best = 0;
        String[] columns = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        try (Cursor cursor = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                columns, null, null, ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY + " DESC")) {
            while (cursor != null && cursor.moveToNext()) {
                String name = cursor.getString(0);
                String number = cursor.getString(1);
                if (name == null || number == null) continue;
                int score = Text.match(spoken, name);
                // Galat insaan ko call/message na jaye: sirf poora naam ya poora shabd
                if (score < 85) score = 0;
                if (family >= 0 && score < 80 && familyOf(name) == family) score = 80;
                if (score == 0 || score < best) continue;
                if (score > best) {
                    result.matches.clear();
                    best = score;
                }
                if (!result.matches.containsKey(name)) result.matches.put(name, number);
            }
        }
        if (result.matches.isEmpty()) result.error = spoken + " नाम contacts में नहीं मिला।";
        return result;
    }

    static List<String> names(Found f) {
        List<String> names = new ArrayList<>(f.matches.keySet());
        return names.subList(0, Math.min(4, names.size()));
    }

    /** wa.me link ke liye number: sirf ankde, desh code ke saath (Bharat maan kar). */
    static String international(String number) {
        boolean plus = number.trim().startsWith("+");
        String d = number.replaceAll("\\D", "");
        if (plus) return d;
        if (d.startsWith("00")) return d.substring(2);
        if (d.length() == 11 && d.startsWith("0")) d = d.substring(1);
        return d.length() == 10 ? "91" + d : d;
    }
}
