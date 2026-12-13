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

## Floating buttons
GENERATE = নতুন unique নাম (অ্যাপে বাছা country ও gender অনুযায়ী) বানিয়ে auto copy। PASTE = copy করা লেখা focused box এ বসায় (PASS auto paste চালু থাকতে হবে)। OTP = copy করা secret key থেকে code বানিয়ে copy।

URL টা কাউকে দেবেন না, GitHub এও রাখবেন না।

## Password pool
অ্যাপের Password pool এ এক লাইনে একটা করে password দিয়ে Add to pool চাপুন। floating এ COPY PASS = পরের password copy, PASTE PASS = পরের password focused box এ বসায়। ব্যবহার হলে সেটা pool থেকে মুছে যায়।

## Floating buttons on/off
অ্যাপের "Floating buttons on/off" এ switch দিয়ে যে button লাগবে না সেটা বন্ধ করুন। সাথে সাথে floating এ কাজ করে।

## Gmail
GENERATE GMAIL = নতুন unique gmail address বানিয়ে auto copy (একবার হলে আর হবে না)। PASTE GMAIL = শেষ বানানো address focused box এ বসায়। Reset used names চাপলে নাম ও gmail দুটোর history মুছে যায়।

## Update করলে data থাকবে
এই version থেকে APK সবসময় একই key দিয়ে sign হয় (app/totp.keystore)। তাই পরের বার `adb install -r app-debug.apk` দিলে saved data মুছবে না।
শুধু এই প্রথমবার আগের app uninstall করতে হবে। repository private রাখুন।

## Gmail pending
GENERATE GMAIL চাপলে address copy হয় ও Pending box আসে। Yes চাপলে SEND বাটনগুলো highlight হয়; যে SEND নম্বরে চাপবেন সেই column এ address যাবে। No চাপলে pending বাদ।

## Recovery mail
যে mail sheet এ সফলভাবে save হয় (Yes → SEND), সেটা app এ Recovery mail হিসেবে জমা থাকে (পরেরটা এলে বদলে যায়)। floating এ COPY RECOVERY চাপলে copy হয়।

## ছোট floating layout
floating এর button গুলো ছোট ও দুই কলামে সাজানো (SEND তিন কলামে), তাই অনেক কম জায়গা নেয়। লেবেল: NAME, GMAIL, PASTE MAIL, PASTE, RECOVERY, COPY PASS, PASTE PASS, PASS, OTP।
