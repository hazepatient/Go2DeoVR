# Go2DeoVR – Zwischenablage → DeoVR (Oculus Go, Android 7.1.1)

## Bauen
1. Ordner in Android Studio öffnen (File > Open), Gradle-Sync abwarten.
2. Build > Build App Bundle(s)/APK(s) > Build APK(s).
3. APK: app/build/outputs/apk/debug/app-debug.apk

## Installieren (Entwicklermodus der Go aktiv)
    adb install -r app-debug.apk
Die App erscheint in der Bibliothek unter "Unbekannte Quellen".

## Benutzen
- Videolink in Opera kopieren → Go2DeoVR starten → DeoVR öffnet den Link.
- Alternativ: in Opera "Teilen" → Go2DeoVR.
- Direkte .mp4-Links funktionieren am zuverlässigsten.

## Test ohne App (prüft, ob DeoVR den Intent annimmt)
    adb shell am start -a android.intent.action.VIEW -d "https://example.com/video.mp4" -t video/mp4 -p com.deovr.gearvr
Falls DeoVR einen anderen Paketnamen hat: `adb shell pm list packages | grep -i deo`
und die Konstante DEOVR in MainActivity.java anpassen.
