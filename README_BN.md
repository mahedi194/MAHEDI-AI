# TANU AI — Android Project ও GitHub APK Build

এই প্রজেক্টটি **Native Android** অ্যাপ। Kotlin এবং Jetpack Compose ব্যবহার করা হয়েছে; WebView নয়।

## ZIP পরীক্ষা করে পাওয়া কনফিগারেশন

| বিষয় | পাওয়া মান |
|---|---|
| Android application module | `:app` (১টি) |
| Language / UI | Kotlin / Jetpack Compose |
| JDK | 17 |
| Gradle | 8.9 (GitHub Actions-এ সেটআপ) |
| Android Gradle Plugin | 8.7.3 |
| Kotlin plugin | 2.0.21 |
| compileSdk / targetSdk | 35 / 35 |
| minSdk | 26 |
| Application ID / namespace | `com.tanu.ai` |
| Version | `1` / `1.0` |

মূল Kotlin source, package, application ID, version, manifest permission এবং app UI রাখা হয়েছে।

## GitHub থেকে APK তৈরি

1. GitHub-এ একটি নতুন Empty Repository তৈরি করুন।
2. এই ZIP Extract করুন।
3. Extract করা `TANU-AI` ফোল্ডারের **ভেতরের সব ফাইল** repository-র root-এ Upload করুন। Hidden `.github` ফোল্ডারটিও অবশ্যই দিতে হবে।
4. `main` অথবা `master` branch-এ Commit করুন।
5. GitHub-এর **Actions → Android APK Build** খুলুন। Push করলে নিজে থেকেই build শুরু হবে। চাইলে **Run workflow** দিয়েও চালাতে পারবেন।
6. Build সফল হলে workflow run খুলে `android-apks-<run number>` Artifact Download করুন।
7. Artifact ZIP Extract করলে তৈরি হওয়া APK পাবেন।

Workflow Gradle project এবং Debug/Release assemble task খুঁজে নেয়। শুধু `app` module আছে—এমন ধরে নেয় না। কোনো APK তৈরি না হলে workflow সফল দেখাবে না।

## APK Signing

- Debug APK Android-এর standard debug key দিয়ে sign হয়।
- GitHub Actions চলার সময় অস্থায়ী CI keystore তৈরি হয়।
- Alias: `mr-tk-auto-build`
- Certificate subject: `CN=Mr TK`
- Random password ও keystore শুধু GitHub runner-এর temporary environment-এ থাকে। Repository-তে commit বা artifact-এ upload হয় না।
- Release signing-এ সমর্থিত V1, V2 ও V3 scheme enable করা হয়েছে।

**গুরুত্বপূর্ণ:** CI-এর অস্থায়ী key আপনার স্থায়ী personal release key নয়। অস্থায়ী key দিয়ে sign করা APK-কে অন্য key দিয়ে sign করা APK দিয়ে সরাসরি update করা যায় না। নিজের app প্রকাশের জন্য personal release keystore নিরাপদে রাখবেন এবং প্রতিবার একই key ব্যবহার করবেন।

CI environment ছাড়া local Release build unsigned হতে পারে, যদি সংশ্লিষ্ট AGP/build variant তা সমর্থন করে। পরে নিজের trusted signing process দিয়ে sign করতে পারবেন।

## Gradle Wrapper সম্পর্কে

আপনার দেওয়া ZIP-এ `gradle-wrapper.jar` ছিল না। `gradlew` ফাইলটি standard complete Gradle Wrapper ছিল না, শুধু system Gradle চালানোর ছোট script ছিল। তাই ভুয়া wrapper JAR তৈরি করা হয়নি। GitHub Actions-এ Gradle 8.9 install করে সরাসরি Gradle চালানো হয়—এ কারণে automated build-এর জন্য wrapper download প্রয়োজন নেই। Local build করতে Gradle 8.9+ install করুন অথবা trusted Gradle installation থেকে standard wrapper generate করুন।

## App-এর বর্তমান সীমাবদ্ধতা

বর্তমান source-এ chat UI, Gemini/Groq provider নির্বাচন, API key settings, Bangla speech recognition input এবং TextToSpeech initialization আছে। এই audit-এ Room chat history, encrypted API key storage, streaming, পূর্ণ live voice conversation বা Android device-action executor যোগ করা হয়নি। API key এখন SharedPreferences-এ থাকে, encrypted নয়—তাই এটিকে নিরাপদ secret storage মনে করবেন না।

## সমস্যা হলে

- **Actions workflow দেখা যাচ্ছে না:** `.github/workflows/android-build.yml` repository root-এ আছে কি না দেখুন।
- **Build শুরু হচ্ছে না:** `main`/`master`-এ push করুন অথবা Actions থেকে Run workflow দিন।
- **SDK/license error:** Android SDK setup step এবং প্রথম Gradle error দেখুন।
- **Dependency error:** Internet এবং Maven repository access পরীক্ষা করুন।
- **App-এ AI response আসছে না:** Settings-এ সঠিক API key ও model ID দিন। APK build সফল হওয়া মানে API key যাচাই হয়েছে—এমন নয়।
- **APK artifact নেই:** যে assemble task fail করেছে তার log দেখুন। APK না পেলে workflow fail করবে।

## Validation রিপোর্ট

ZIP-এর ফাইল কাঠামো, Gradle configuration, workflow এবং source preservation পরীক্ষা করা হয়েছে। এই execution environment-এ Gradle/Android SDK build চালানোর ব্যবস্থা ছিল না। তাই এখানে Kotlin compilation বা APK build বাস্তবে চালিয়ে যাচাই করা হয়নি। GitHub Actions-এ প্রথম build-ই হবে প্রকৃত build validation।


## SDK Setup Error: `Failed to find package ...`

GitHub Actions-এর SDK setup-এ package list multiline দিলে `setup-android` action-এর
space-delimited input-এর সঙ্গে newline মিশে ভুল package argument তৈরি হতে পারে।
নতুন workflow-তে action দিয়ে শুধু command-line tools সেটআপ হয়; এরপর আলাদা Bash
step-এ `sdkmanager --install` দিয়ে প্রতিটি package আলাদা quoted argument হিসেবে
ইনস্টল হয়। এতে `platforms;android-35`-এর semicolon-ও shell command separator
হিসেবে ভুলভাবে ব্যাখ্যা হয় না।

এই পরিবর্তন SDK package installation-এর আগের workflow error ঠিক করার জন্য।
GitHub Actions-এ সম্পূর্ণ Gradle build এবং APK generation এখনো আলাদাভাবে সফল
হতে হবে; এই ZIP তৈরির পরিবেশে remote GitHub runner চালিয়ে পরীক্ষা করা হয়নি।


CI signing note: temporary release keystore is explicitly generated and loaded as JKS; the CI store and key passwords match. This is not a permanent personal release key.
