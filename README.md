# राजस्थान सरकार शिक्षा विभाग — आयकर गणना प्रपत्र (FY 2026-27) Offline Android App

यह एक **100% Offline Android App** है, जो राजस्थान सरकार के शिक्षा विभाग की FY 2026-27 Excel Utility (GA55A & Tax New Regime) पर आधारित है।

## मुख्य विशेषताएँ
- **100% Offline:** बिना इंटरनेट के काम करता है, सारा डेटा फोन की Room (SQLite) Database में सुरक्षित रहता है।
- **Multi-Employee Support:** कई कर्मचारियों के डेटा अलग-अलग प्रोफाइल में सेव करें, डुप्लीकेट करें, और JSON बैकअप लें।
- **Exact GA55A & Tax (New Regime) Structure:**
  - `GA55A`: 26 कॉलम, 12 माह (Mar-26 से Feb-27) + 8 Arrear/Surrender/Bonus/Other रो + Total + Signatures (A4 Landscape प्रिंट/PDF)।
  - `Tax (New Regime)`: Row 1 से 39 + Payable/Refundable + Slabs + 87A Rebate/Marginal Relief + 4% Cess + Signatures (A4 Portrait प्रिंट/PDF)।
  - **Combined 2-Page PDF:** आगे-पीछे (Front & Back) प्रिंट के लिए एक ही PDF में दोनों शीट्स।

## GitHub से APK कैसे बनाएं? (बिना Android Studio के)
1. GitHub.com पर एक नया Repository बनाएं (जैसे `RajTaxCalc2026`)।
2. इस पूरे फोल्डर की सभी फाइलें (`.github` फोल्डर सहित) उस Repository में Upload या `git push` करें।
3. Repository के **Actions** टैब में जाएं — **"Build Android APK"** workflow अपने आप चलेगा।
4. Build पूरा (हरा टिक ✓) होने पर उस Run पर क्लिक करें और नीचे **Artifacts** से **`RajTaxCalc-FY2026-27-Debug-APK`** डाउनलोड करें।
5. Zip खोलकर `app-debug.apk` को अपने Android फोन में इंस्टॉल करें।
