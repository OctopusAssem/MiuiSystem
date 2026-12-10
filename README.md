# MiuiSystem | مانجر الروت المقنّع

[العربية](#العربية) · [English](#english)

## العربية

مانجر روت **مقنّع** (fork من BakaSU) باسم **MiuiSystem** — بيقول لأي تطبيق إنه "إعدادات MiUI" مش مانجر روت.

- الباكدج: `com.miui.systemapp` · المانجر المقبول في الكيرنل: موديول `ksu-miuisig-android15-6.6.ko` بتوقيعنا (مدخل Custom signature)
- مبني خصيصاً لـ **Redmi 15C / POCO C85 (dew)** — HyperOS TW `OS2.0.204.0.VBNTWXM` — KMI `android15-6.6` (4K)
- **التنزيل:** https://github.com/OctopusAssem/MiuiSystem/releases/tag/v1.0.1-miui
- التوثيق الكامل (الطريقة + SUSFS + النتائج): https://github.com/OctopusAssem/dew-lkm-susfs
- نتيجة اختبار كشف الروت: **100% بدون كشف**

البناء: `Actions → Build Manager` (workflow_dispatch على التاج) — بيطلع APK موقّع بكيستور المشروع + `ksu.ko` مرفقين على الريليز تلقائياً.

## English

A **spoofed** root manager (fork of BakaSU) named **MiuiSystem** — apps that look for a root manager by name/package find nothing.

- Package: `com.miui.systemapp` · Accepted kernel module: `ksu-miuisig-android15-6.6.ko` with OUR signature (Custom signature entry)
- Built for **Redmi 15C / POCO C85 (dew)** — HyperOS TW `OS2.0.204.0.VBNTWXM` — KMI `android15-6.6` (4K)
- **Download:** https://github.com/OctopusAssem/MiuiSystem/releases/tag/v1.0.1-miui
- Full documentation (method + SUSFS + results): https://github.com/OctopusAssem/dew-lkm-susfs
- Root-detection test: **100% undetected**

Build: `Actions → Build Manager` (workflow_dispatch on the tag) — produces the signed APK + `ksu.ko`, both auto-attached to the release.

---
Fork of [BakaSU](https://github.com/Baka-SU/BakaSU) — GPL-2.0. Credits: BakaSU team, simonpunk (susfs4ksu), inforcqb (susfs4ksu-for-lkm).
