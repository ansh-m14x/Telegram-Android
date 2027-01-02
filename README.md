# Devgram

A Telegram client for Android with extra features, made by [Ansh-m14x](https://github.com/ansh-m14x).
Based on the official [Telegram for Android](https://github.com/TelegramMessenger/Telegram-Android) 13.5.0. Devgram is not an official Telegram app.

The app code is on the [`material3`](../../tree/material3) branch.

## Features

### Look
- Material 3 interface (follows wallpaper colors on Android 12+)
- Devgram name, logo and splash screen
- Avatar shape: any step from square to circle
- New switch style
- Hide divider lines
- Hide the floating button on the chat list
- Hide stories
- Hide unread counters on folder tabs
- Custom chat list title
- Custom font (TTF or OTF)
- Home screen shortcut with your own photo as its icon

### Chats
- Message details: message, chat and sender IDs, time, file size
- Seconds in message time
- Animated effects in private chats
- Hide Premium emoji in the keyboard
- Download speed shown on files

### Privacy and safety
- Private notes, encrypted with their own password
- Hide your phone number in Settings
- Confirm before calling

### Tools
- Download manager for direct web links, with pause and resume
- User ID on profiles
- Check for updates, with an automatic release for every build

Most features are switched on in **Settings → Devgram Settings**.
Private notes and Settings are icons at the top of the chat list.

## Building with GitHub Actions
1. Add these repository secrets: `TG_API_ID`, `TG_API_HASH`, `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`.
2. Open **Actions → Build Devgram → Run workflow**.
3. Download the APK from **Releases**. It is built for arm64 phones.

## Support
- Telegram: [@Ansh_m14x](https://t.me/Ansh_m14x)
- GitHub: [ansh-m14x](https://github.com/ansh-m14x)
- [Donate](https://t.me/ServerHive_bot?start=dev_JSM886)

## License
Same license as Telegram for Android (GPL v2). The original README follows.

---

## Telegram messenger for Android

[Telegram](https://telegram.org) is a messaging app with a focus on speed and security. It’s superfast, simple and free.
This repo contains the official source code for [Telegram App for Android](https://play.google.com/store/apps/details?id=org.telegram.messenger).

## Creating your Telegram Application

We welcome all developers to use our API and source code to create applications on our platform.
There are several things we require from **all developers** for the moment.

1. [**Obtain your own api_id**](https://core.telegram.org/api/obtaining_api_id) for your application.
2. Please **do not** use the name Telegram for your app — or make sure your users understand that it is unofficial.
3. Kindly **do not** use our standard logo (white paper plane in a blue circle) as your app's logo.
3. Please study our [**security guidelines**](https://core.telegram.org/mtproto/security_guidelines) and take good care of your users' data and privacy.
4. Please remember to publish **your** code too in order to comply with the licences.

### API, Protocol documentation

Telegram API manuals: https://core.telegram.org/api

MTproto protocol manuals: https://core.telegram.org/mtproto

### Compilation Guide

**Note**: In order to support [reproducible builds](https://core.telegram.org/reproducible-builds), this repo contains dummy release.keystore,  google-services.json and filled variables inside BuildVars.java. Before publishing your own APKs please make sure to replace all these files with your own.

You will require Android Studio 2025.1.4, Android NDK 27.2.12479018 and Android SDK 36.

1. Clone the Telegram source code with its submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/DrKLO/Telegram.git Telegram
   ```
   In case you forgot the `--recursive` flag, change to the `Telegram` directory and run:
   ```bash
   git submodule init && git submodule update --init --recursive --depth=1
   ```
2. Copy your release.keystore into TMessagesProj/config
3. Fill out RELEASE_KEY_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_STORE_PASSWORD in gradle.properties to access your  release.keystore
4.  Go to https://console.firebase.google.com/, create two android apps with application IDs org.telegram.messenger and org.telegram.messenger.beta, turn on firebase messaging and download google-services.json, which should be copied to the same folder as TMessagesProj.
5. Open the project in the Studio (note that it should be opened, NOT imported).
6. Fill out values in TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java – there’s a link for each of the variables showing where and which data to obtain.
7. You are ready to compile Telegram.

### Localization

We moved all translations to https://translations.telegram.org/en/android/. Please use it.
