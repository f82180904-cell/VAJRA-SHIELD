# Jarvis AURIX (Android)

**Your Phone. Your Intelligence. Your Control.**
Hindi, Hinglish aur English mein bolkar phone chalane wala assistant. Android 8 ya naya.

Ye app abhi kisi asli phone par test nahi hui hai. GitHub Actions par build, command-samajhne ke test aur
emulator par kuch basic jaanch hoti hai. Mic, awaaz, WhatsApp jaise kaam sirf asli phone par parkhe ja sakte hain.

## Install

1. Purana Jarvis uninstall karein (har build ki signing key alag hoti hai).
2. **Actions** tab → "Jarvis APK banao" ki sabse nayi build → **Artifacts → Jarvis-APK** → zip extract karein.
3. **Jarvis-Full.apk** install karein. Play Protect roke to Play Protect band mat kijiye; **Jarvis-Lite.apk** lein
   (usme screen par tap/type aur notification padhna nahi hai).

## Setup (ek baar)

1. App kholein → Mic, Contacts, Phone, Notification: **Allow**.
2. **Settings → Permissions** mein baaki chalu karein: Screen control, Doosre apps ke upar dikhana,
   Notification padhna, Silent/DND, Brightness, Battery bachat se chhoot.
   "Restricted setting" aaye to: App info → ⋮ → **Allow restricted settings**.
3. Xiaomi/Vivo/Oppo/Realme: App info → **Autostart** on, Battery **No restrictions**.
4. **Home** par "Background mein sunna" chalu karein.
5. Google app ko mic permission dein. Hindi offline speech bhi download kar sakte hain.
   Awaaz ke liye "Speech Services by Google" mein Hindi voice data chahiye.
6. (Optional) **Settings → AI dimaag** mein apni Gemini API key daalein.

## Istemal

"Jarvis" boliye, phir kaam. Chup rahenge to wo poochhegi: "जी, आपको क्या चाहिए?"
Naam Settings se badal sakte hain.

| Boliye | Kya hota hai |
|---|---|
| यूट्यूब खोलो / zara camera khol do | App khulta hai |
| पापा को कॉल करो | Call |
| रवि को व्हाट्सएप पर मैसेज भेजो कि कल आना | Likhta hai, **पूछकर** bhejta hai |
| 4 baje Gemini khol dena aur ye script likhna | Script poochhta hai, 4 baje chalata hai |
| हर दिन सुबह 8 बजे यूट्यूब खोलना | Roz ka task |
| gemini se pucho black hole kya hota hai | Gemini app mein likhkar poochhta hai |
| python tutorial search karke pehla result kholo | Web search, pehla result |
| youtube par arijit singh ke gaane chalao | Search karke pehla video |
| torch jalao, volume badhao, brightness kam karo, silent karo | Device control |
| neeche scroll karo, back jao, login button dabao, type karo … | Screen control |
| notification padho / screen padho | Bolkar sunata hai |
| 10 minute ka timer, subah 7 baje alarm, 6 baje dawai ki yaad dilana | Alarm, timer, reminder |
| yaad rakho ki … / kya yaad hai | Yaadein |
| jab battery 20 percent ho to batao | Trigger |
| ruko / bas | Sab rok deta hai |

AI key ho to isse alag baatein aur kaam bhi samajhne ki koshish karta hai.
"AI screen control" (alag se chalu karna padta hai) screen dekhkar tap/type karta hai.

## Kya chalta hai, kya nahi

| Hissa | Haalat |
|---|---|
| Hindi/Hinglish commands, multi-step, schedule, reminders, memory | Bana hua |
| Background wake word (offline, Vosk) | Bana hua; asli phone par pehchaan jaanchni baaki |
| Screen tap/type/scroll, notification padhna | Permission chahiye; har app mein ek jaisa nahi chalega |
| Khuli baatcheet, mushkil kaam, AI screen control | Apni Gemini key aur internet chahiye |
| Phone ka lock kholna, WiFi/Bluetooth seedha badalna, app force-band karna | Android ki rok |
| Restart ke baad mic apne aap chalu karna | Android ki rok; notification par ek tap |
| Location wale triggers, email apne aap bhejna, cloud sync | Nahi bana |

Design AURIX spec par hai, par code Java aur custom views mein hai (Kotlin/Compose/Room nahi).

## Suraksha aur privacy

- Wake word phone ke andar hi pehchana jata hai. Background sunte waqt notification hamesha dikhta hai.
- Naam ke baad ki baat phone ki speech service (aam taur par Google) sunti hai; wo internet use kar sakti hai.
- Internet permission sirf inke liye: Gemini (aapki key), mausam (Open-Meteo, sheher ka naam), web khojna
  (Google; "pehla result" ke liye DuckDuckGo).
- AI key ho to aapke sawal aur haal ki chat Google Gemini ko jati hai. Muft tier mein Google use data se products
  sudhar sakta hai aur insaan padh sakte hain. API ki shart 18+ hai.
- "AI screen control" chalu ho to us kaam ke dauran screen ka text bhi Gemini ko jata hai (password box nahi;
  lambe number chhupa diye jate hain).
- Message bhejne, risky button aur sab tasks mitane se pehle poochha jata hai. Bank/UPI/payment apps ke andar
  koi tap/type nahi. Password/OTP box mein nahi likhta.
- API key Android Keystore se encrypt hoti hai. Baaki data app ke private storage mein.
- Unlocked phone par koi bhi bolkar chala sakta hai. Anjaan "Jarvis APK" ko Accessibility mat dijiye.

## Code

`app/src/main/java/com/myjarvis/app/`: `Parser` (command samajhna), `Actions` (phone ke kaam), `Assistant`
(plan, confirm, AI), `Agent` (screen automation), `Voice`/`WakeService` (sunna), `Safety` (rok-tok),
`Scheduler`, `MainActivity` (UI). Tests: `tests/ParserTest.java`.
