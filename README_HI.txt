JARVIS Android Starter (पहला बेसिक वर्जन)

इस प्रोजेक्ट में अभी ये काम हैं:
- हिंदी voice recognition (फोन के speech service पर निर्भर)
- हिंदी में आवाज़ से जवाब (फोन के Text-to-Speech पर निर्भर)
- टॉर्च चालू/बंद
- WhatsApp, Chrome और YouTube खोलना

महत्वपूर्ण सीमाएँ:
- यह तैयार APK नहीं, Android Studio प्रोजेक्ट का सोर्स कोड है।
- फोन के सभी ऐप, स्क्रीन टच, पासवर्ड या निजी डेटा को नियंत्रित नहीं करता।
- SMS/कॉल भेजना, Accessibility automation और ChatGPT online integration अभी शामिल नहीं हैं।
- ChatGPT API key को कभी भी APK में hard-code न करें।

Build:
GitHub Actions workflow "Build JARVIS APK" हर push पर और मैन्युअल Run workflow से APK बनाएगा।
Build सफल होने पर Actions run के Artifacts भाग से JARVIS-debug-apk डाउनलोड करें।
यह debug APK है; Play Store release signing नहीं है।
