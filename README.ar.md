<div align="center">

# ChimeraWire

**عميل VPN مجاني متعدد الأنوية لأندرويد لتجاوز الرقابة، مع تجاوز محلي مدمج لا يحتاج إلى خادم.**

[![Android](https://img.shields.io/badge/Android-8%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/voksed/ChimeraWire)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a-555?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20·%20Material%203-FFB690?style=flat-square)](https://developer.android.com/jetpack/compose)
[![CI](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml/badge.svg)](https://github.com/voksed/ChimeraWire/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.2.4-success?style=flat-square)](https://github.com/voksed/ChimeraWire/releases/latest)

[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [中文](README.zh.md) · **العربية** · [Français](README.fr.md)

</div>

---

## ما هو

**ChimeraWire** عميل أندرويد مكتوب من الصفر بـ Kotlin و Jetpack Compose فوق `VpnService` الأصلي. يضم عدة أنوية أصلية ويختار المناسبة لخادمك: VLESS/REALITY وWireGuard وAmneziaWG وHysteria2 وTUIC وWARP. ويستطيع محرك **Black Wall** تجاوز الحجب حسب اسم الموقع دون أي خادم.

---

## الجديد في 1.2.4

- أُعيد بناء Black Wall حول **اختبار الحجب** الذي يجد تقنية تعمل على شبكتك ويتحقق منها بتحميل صفحة حقيقية
- **محرر الاستراتيجية** و**الوضع الهجين** (المواقع المختارة مباشرة والباقي عبر VPN) وسجل الاختبار
- إصلاح الأعطال: جسر النفق صار **hev-socks5-tunnel مبنيًا من المصدر**
- يعيد VPN الاتصال تلقائيًا عند تغيّر الشبكة
- **تقرير مشكلة** مع إخفاء البيانات الحساسة وفحص «لماذا لا يتصل؟»
- arm64-v8a فقط؛ أزيلت المكتبة المغلقة ودردشة P2P

---

## Black Wall: تجاوز دون خادم

كثيرًا ما يحجب المزوّدون موقعًا بقراءة اسمه (SNI) في أول حزمة TLS. يغيّر Black Wall طريقة إرسال هذه الحزمة (قطع صغيرة، تقسيم سجل TLS، بايت عاجل، مقطع خارج الترتيب) كي لا يتعرف عليها المرشّح بينما يستلمها الموقع كاملة.

1. **الاختبار**: فحص DNS وTCP وTLS لمواقع قائمتك؛ تُجرَّب التقنيات مرارًا ولا يُحتفظ إلا بما يحمّل صفحة حقيقية، لكل من Wi-Fi والشبكة الخلوية على حدة
2. **التشغيل** دون خادم، أو تفعيل **الوضع الهجين** فوق خادم VPN
3. **الضبط** يدويًا في محرر الاستراتيجية وفحص إعداداتك على مواقعك

### ما لا يفعله

- **ليس خصوصية**: دون خادم VPN يظل المزوّد يرى العناوين التي تتصل بها ولا يتغير عنوان IP
- **ليس ضمانًا**: أساليب الحجب تختلف وتتغير، وقد لا يعمل في ظل رقابة مشددة
- الحجب حسب عنوان IP أو خنق الاستضافة الأجنبية يتطلب خادمًا. اتصالات REALITY لا تُجزَّأ لأنه يخفي مصافحته بنفسه

---

## المزايا

- **Kill Switch** (داخل التطبيق مع إرشاد لإعداد النظام «دائم التشغيل») وحماية من تسرب IPv6
- **النفق المقسّم**: التطبيقات المختارة فقط عبر VPN، أو الكل عدا المختارة
- **اتصال تلقائي** وإعادة اتصال عند تغيّر الشبكة
- **نفق مزدوج** (متعدد القفزات)
- استيراد الخوادم برابط أو QR، اشتراكات تتحدث تلقائيًا، نسخ احتياطي مشفّر
- إحصاءات ورسم بياني وخريطة للحركة؛ سجلات الأنوية
- **الأدوات**: تدقيق DNS، اختبار التسرب، فاحص الحزم، تتبع المسار، فاحص TLS، فحص البصمة، ماسح المنافذ، طرفية
- **تقرير مشكلة** يخفي المفاتيح وUUID وكلمات المرور وعناوين IP والنطاقات؛ **فحص الاتصال** يكشف الانقطاع قرب 16 كيلوبايت
- مشاركة ملف APK المثبّت من الإعدادات
- زر **الطوارئ**، تمويه الأيقونة (آلة حاسبة / ملاحظات)، تزييف GPS
- واجهة Material 3: سمات فاتحة وداكنة وAMOLED، وMaterial You على أندرويد 12+
- **6 لغات**: English وРусский وEspañol و中文 والعربية وFrançais

---

## البروتوكولات

VLESS (REALITY / TLS / WS / gRPC) وVMess وTrojan وShadowsocks وWireGuard وAmneziaWG وHysteria2 وTUIC وCloudflare WARP.

الاستيراد من روابط `vless://` `vmess://` `ss://` `trojan://` `wireguard://` `hysteria2://` `tuic://` وإعدادات WireGuard/AmneziaWG INI وAmnezia JSON ورموز QR وروابط الاشتراك.

---

## الأنوية

| النواة | المكتبة الأصلية | الوظيفة |
|---|---|---|
| **Xray-core** 26.3.27 | `libxray_core.so` | VLESS / VMess / Trojan / Shadowsocks / WireGuard |
| **sing-box** 1.13.12 | `libsingbox.so` | Hysteria2 / TUIC / وسائل نقل حديثة |
| **AmneziaWG** 0.2.18 | `libamneziawg.so` | تمويه AmneziaWG (Jc / S1-S4 / H1-H4 / I1-I5) |
| **Hysteria2** | `libhysteria2.so` | بروتوكول Hysteria2 عبر QUIC |
| **hev-socks5-tunnel** 2.20.0 | `libhev-socks5-tunnel.so` | جسر بين نفق أندرويد والأنوية، مبني من المصدر |
| **Cloudflare WARP** | (WireGuard) | تسجيل واتصال WARP |

---

## التنزيل والتثبيت

نزّل `ChimeraWire-<الإصدار>-arm64-v8a.apk` من [**Releases**](https://github.com/voksed/ChimeraWire/releases/latest). يتطلب أندرويد 8 أو أحدث على جهاز **ARM بـ64 بت**؛ لا توجد نسخة x86 أو 32 بت. يفحص التطبيق التحديثات عند التشغيل ويمكنه تثبيتها.

---

## البناء من المصدر

المتطلبات: JDK 17 وAndroid SDK ‏(API 34). تُقرأ بيانات التوقيع من `keystore.properties` (غير مرفوع إلى git) أو من متغيرات البيئة، وليست في المستودع.

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

يظهر الملف في `android/app/build/outputs/apk/release/app-arm64-v8a-release.apk`. مع كل دفعة تُشغَّل الاختبارات ويُبنى APK وتُفحص الأنوية (ملف CI موقّع بمفتاح مؤقت). الإصدارات وSHA-256 وطريقة بناء المكتبات في [THIRD_PARTY.md](THIRD_PARTY.md).

---

## الرخصة

GPLv3، انظر [LICENSE](LICENSE). الأنوية المضمّنة ورخصها: [THIRD_PARTY.md](THIRD_PARTY.md).

---

## الخصوصية

بلا تحليلات ولا حسابات ولا خوادم خاصة بنا. ما يتصل به التطبيق من تلقاء نفسه مذكور في [سياسة الخصوصية](PRIVACY.ar.md)؛ انظر أيضًا [سياسة الأمان](SECURITY.md).
