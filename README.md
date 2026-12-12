<p align="center">
  <img src="assets/icon.svg" width="132" alt="Nova AI icon" />
</p>

<h1 align="center">Nova AI</h1>

<p align="center">
  تطبيق دردشة Android أصلي بواجهة عربية، يعمل بمفتاحك ورابط الـ API والموديل الذي تختاره.
</p>

<p align="center">
  <a href="../../releases/latest"><b>تحميل APK</b></a>
</p>

## المزايا

- واجهة عربية RTL مبنية بالكامل بـ Kotlin وJetpack Compose، مع وضع داكن وفاتح.
- قوالب جاهزة لـ **OpenAI، OpenRouter، NVIDIA، Grok / xAI، DeepSeek، Google Gemini**.
- إضافة أي مزوّد مخصص يدعم `OpenAI Chat Completions` أو Gemini API.
- إدخال اسم الموديل يدويًا أو جلبه تلقائيًا من `/models`.
- بث الردود مباشرة (SSE)، إيقاف التوليد، وإعادة التوليد.
- عرض Markdown وكتل الأكواد مع زر نسخ.
- عرض سلسلة التفكير للموديلات التي ترجع `reasoning_content`.
- حفظ المحادثات والمزوّدين محليًا على الجهاز.
- أيقونة متكيفة وشاشة بداية Splash أصلية.
- تصدير نسخة احتياطية JSON ومشاركتها (من دون مفاتيح API).

## إضافة مزوّد

1. افتح **الإعدادات ← المزوّدون ← إضافة مزوّد**.
2. اختر القالب أو اكتب رابطًا مخصصًا.
3. أدخل `API Key` واسم الموديل.
4. اضغط أيقونة التحديث بجانب الموديل لجلب القائمة المتاحة.
5. احفظ، ثم اختر الموديل من الشريط العلوي وابدأ الدردشة.

### أمثلة روابط

| المزوّد | رابط API |
|---|---|
| OpenAI | `https://api.openai.com/v1` |
| OpenRouter | `https://openrouter.ai/api/v1` |
| NVIDIA | `https://integrate.api.nvidia.com/v1` |
| Grok / xAI | `https://api.x.ai/v1` |
| DeepSeek | `https://api.deepseek.com/v1` |
| Google Gemini | `https://generativelanguage.googleapis.com/v1beta` |

يمكن ترك المفتاح فارغًا عند استخدام خادم محلي مثل Ollama أو LM Studio.

## البناء

```bash
./gradlew :app:assembleRelease
```

أو ارفع المشروع إلى GitHub؛ سيبني ملف `.github/workflows/android.yml` الـ APK تلقائيًا وينشره في **Releases**.

متطلبات البناء: JDK 17، Android SDK 35، Gradle 8.9 أو أحدث.

## الأمان

- لا يوجد خادم وسيط أو حساب Nova AI. الطلبات تذهب مباشرة من جهازك إلى المزوّد.
- المفاتيح تُحفظ في تخزين التطبيق الخاص على الجهاز، وليست في سحابة Nova، ولا تدخل في النسخ الاحتياطي أو ملف التصدير.
- عند حذف التطبيق تُحذف بياناته ومفاتيحه معه.
- مفاتيح API في تطبيقات الهاتف لا توفر حماية مطلقة ضد جهاز مخترق أو نسخة احتياطية غير مشفرة؛ استخدم مفاتيحًا محدودة الصلاحية والرصيد.

## البنية

```text
app/src/main/java/app/nova/chat/
├── data/       النماذج، القوالب، والتخزين المحلي
├── network/    OpenAI-compatible + Gemini streaming
├── ui/         Compose screens, components, theme
├── ChatViewModel.kt
├── NovaApp.kt
└── MainActivity.kt
```
