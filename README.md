# TOTP Tool Pro

## APK build (GitHub)
1. zip extract করে সব ফাইল repository তে upload করুন।
2. `.github/workflows/apk.yml` আগে থেকে থাকলে সেটাই রাখুন।
3. Actions ট্যাব থেকে totp-apk ডাউনলোড করুন।

## Install
`adb uninstall com.example.totptool` (saved account ও password মুছে যাবে)
`adb install app-debug.apk`

## Google Sheet
1. Sheet > Extensions > Apps Script এ `SheetScript.gs` paste করে Save দিন।
2. Deploy > New deployment > Web app. Execute as: Me, Access: Anyone.
3. `/exec` URL অ্যাপের Google Sheet বক্সে save করুন।
4. floating tool Stop করে আবার Start করুন।

URL টা কাউকে দেবেন না, GitHub এও রাখবেন না।
