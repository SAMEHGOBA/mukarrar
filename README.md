# مكرر

تطبيق بيفحص ذاكرة الموبايل ويلاقي الملفات المكررة.

- الباكدج: `com.sam.mukarrar`
- آخر إصدار منشور: 1.6 (versionCode 7)
- أقل نظام: أندرويد 8.0 (API 26)
- بيتبني على Android 14 (API 34)

## التحديث

الإصدار 1.5 مفيهوش تحديث جوه التطبيق: التطبيق مش بيسأل GitHub ولا أي سيرفر عن إصدار أحدث، ومش طالب صلاحية الإنترنت أصلاً، فمش قادر يتصل بالشبكة. أي إصدار جديد هينزل هنا في صفحة Releases، وهتحتاج تنزّله وتثبّته بيدك.

This build has no in-app updater: it does not check GitHub or any server for a newer version, and it does not even hold the INTERNET permission. Every update has to be downloaded from Releases and installed by hand.

## الصلاحيات

- `MANAGE_EXTERNAL_STORAGE` و`READ_EXTERNAL_STORAGE`: عشان يقدر يقرا الملفات على الجهاز ويقارنها.
- `FOREGROUND_SERVICE` و`FOREGROUND_SERVICE_DATA_SYNC` و`WAKE_LOCK`: الفحص بيكمل في الخلفية من غير ما الشاشة تفضل مفتوحة.
- `POST_NOTIFICATIONS`: إشعار بيتابَع بيه الفحص.

مفيش صلاحية إنترنت، ومفيش أي حاجة بتترفع على أي سيرفر.

## السورس

السورس مش في الريبو ده. اللي موجود هو الـAPK المنشور في صفحة Releases ونسخة منه هنا في الشجرة. هيتضاف السورس لما يتوفر.
