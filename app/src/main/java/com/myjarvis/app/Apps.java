package com.myjarvis.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.List;

/** Bole gaye naam se installed app dhoondhta hai. */
final class Apps {
    private Apps() {
    }

    static final class App {
        final String label;
        final String pkg;

        App(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }
    }

    private static final String[][] ALIASES = {
            {"youtube", "com.google.android.youtube"},
            {"whatsapp", "com.whatsapp", "com.whatsapp.w4b"},
            {"chrome|browser", "com.android.chrome"},
            {"gemini|google gemini", "com.google.android.apps.bard"},
            {"chatgpt|chat gpt", "com.openai.chatgpt"},
            {"claude", "com.anthropic.claude"},
            {"copilot", "com.microsoft.copilot"},
            {"perplexity", "ai.perplexity.app.android"},
            {"phonepe|phone pe|fone pe", "com.phonepe.app"},
            {"google pay|gpay|g pay", "com.google.android.apps.nbu.paisa.user"},
            {"play store|playstore", "com.android.vending"},
            {"maps|google maps|map|naksha", "com.google.android.apps.maps"},
            {"gmail|mail", "com.google.android.gm"},
            {"instagram|insta", "com.instagram.android"},
            {"facebook", "com.facebook.katana", "com.facebook.lite"},
            {"telegram", "org.telegram.messenger"},
            {"snapchat", "com.snapchat.android"},
            {"spotify", "com.spotify.music"},
            {"photos|gallery|galery|photo", "com.google.android.apps.photos", "com.miui.gallery",
                    "com.sec.android.gallery3d", "com.coloros.gallery3d", "com.vivo.gallery"},
            {"google", "com.google.android.googlequicksearchbox"},
            {"clock|ghadi", "com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock"},
            {"calculator", "com.google.android.calculator", "com.sec.android.app.popupcalculator",
                    "com.miui.calculator", "com.coloros.calculator"},
            {"contacts", "com.google.android.contacts", "com.samsung.android.app.contacts", "com.android.contacts"},
            {"messages|message", "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms"},
            {"files|file manager", "com.google.android.apps.nbu.files", "com.sec.android.app.myfiles",
                    "com.mi.android.globalFileexplorer"},
    };

    static List<App> all(Context c) {
        PackageManager pm = c.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<App> apps = new ArrayList<>();
        for (ResolveInfo info : pm.queryIntentActivities(launcher, 0)) {
            apps.add(new App(info.loadLabel(pm).toString(), info.activityInfo.packageName));
        }
        return apps;
    }

    static App find(Context c, String spoken) {
        List<App> apps = all(c);
        String wanted = Text.squash(spoken);
        for (String[] alias : ALIASES) {
            boolean named = false;
            for (String n : alias[0].split("\\|")) named |= Text.squash(n).equals(wanted);
            if (!named) continue;
            for (int i = 1; i < alias.length; i++) {
                for (App a : apps) {
                    if (a.pkg.equals(alias[i])) return a;
                }
            }
        }
        App best = null;
        int bestScore = 0;
        for (App a : apps) {
            int score = Text.match(spoken, a.label);
            if (score > bestScore
                    || (score == bestScore && score > 0 && best != null && a.label.length() < best.label.length())) {
                best = a;
                bestScore = score;
            }
        }
        return bestScore >= 40 ? best : null;
    }
}
