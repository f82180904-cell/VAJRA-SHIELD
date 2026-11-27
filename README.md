# Mera Jarvis (Android)

Aawaaz se phone chalane wala app. Android 8 ya naya chahiye. iPhone par nahi chalega.

**Zaroori baat:** ye code abhi tak asli APK bana kar ya kisi phone par chala kar test NAHI hua hai.
Command samajhne wala hissa test hua hai. Agar build ya phone mein error aaye to uska screenshot bhej dein.

## APK kahan milegi

Is branch (`jarvis-app`) mein code pehle se hai. Har push par APK apne aap banti hai.
GitHub par login karke **Actions** tab kholein, "Jarvis APK banao" ki hare ✓ wali build chunein.

1. Hare ✓ wali build kholein, neeche **Artifacts → Jarvis-APK** download karein.
2. Files app mein us zip ko extract karein. Andar do APK honge:
   - **Jarvis-Full.apk**: saare features, screen control ke saath. Pehle ise try karein.
   - **Jarvis-Lite.apk**: bina screen control (Back, scroll, click, type, screenshot, lock nahi).
3. APK par tap karke install karein. Phone "unknown apps" ki ijazat maange to Files app ko dein, aur install ke baad wapas band kar dein.

### Agar Play Protect install rok de
India mein Google, bahar se install hone wale Accessibility wale apps ko rok sakta hai.
Aisa ho to **Play Protect band mat kijiye**. **Jarvis-Lite.apk** install karein,
aur screen control ke liye Google ka **Voice Access** app use karein (English mein).

## Pehli baar setup

1. Jarvis kholein → **Mic, Contacts, Call permission** → Allow.
2. (Full version) **Screen control ON karein** → Installed apps → Jarvis → On.
   "Restricted setting" likha aaye to: Settings → Apps → Jarvis → ⋮ → **Allow restricted settings**, phir dobara try karein.
3. Screen par neela **J** button aayega. Kisi bhi app ke upar use dabakar boliye.

Bina haath lagaye shuru karne ke liye "Hey Google, open Jarvis" try karein. Jarvis khulte hi sunne lagta hai.

## Commands

| Boliye | Kya hoga |
|---|---|
| YouTube kholo / Camera kholo | App khulega |
| Mummy ko call karo | Seedha call lagega |
| Rahul ko WhatsApp message bhejo main aa raha hoon | Message likha hua khulega |
| Rahul ko SMS bhejo kal milte hain | SMS likha hua khulega |
| YouTube par Arijit Singh chalao | YouTube search |
| Google karo aaj ka mausam | Google search |
| Delhi ka rasta batao | Map |
| Torch on karo / Torch band karo | Torch |
| Volume badhao / Volume kam karo | Media volume |
| Subah 7 baje ka alarm lagao | Alarm |
| 5 minute ka timer lagao | Timer |
| Time kya hua / Battery kitni hai | Bolkar batayega |
| Agla gaana / Gaana roko | Music control |
| WiFi settings kholo | Settings (on/off aapko dabana hoga) |
| Back / Home / Recent apps | Full version |
| Neeche scroll karo / Upar scroll karo | Full version |
| Search par click karo / Send dabao | Full version |
| Type karo namaste | Full version (pehle box par tap karein) |
| Notification dikhao / Screenshot lo / Phone lock karo | Full version |

Contact ka naam waise hi boliye jaise phone mein save hai (poora shabd).

## Is version mein kya NAHI hai
- Hamesha sunne wala "Hey Jarvis" wake word
- Lock screen par kaam karna
- ChatGPT jaisi baat-cheet (ye tay commands samajhta hai)
- Khud se WhatsApp/SMS bhejna, ya WiFi/Bluetooth khud on-off karna

## Suraksha aur privacy
- App ke paas internet permission nahi hai. Awaaz ko text mein phone ki speech service (aam taur par Google) badalti hai, jo internet use kar sakti hai.
- Screen control bahut taqatwar permission hai. Bank/UPI app use karte waqt ise band rakhna behtar hai.
- Unlocked phone par koi bhi is app ko bolkar chala sakta hai.
- Internet se mile anjaan "Jarvis APK" ko Accessibility permission mat dijiye.

## Dhyan rahe
Har nayi build ki signing key alag hoti hai, isliye naya version daalne se pehle purana uninstall karein.
