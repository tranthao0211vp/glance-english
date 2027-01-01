# Glance English

Learn English words from your Android lock screen. Each word comes with its IPA transcription, a definition in simple English and an example sentence. The app interface is in Vietnamese.

- Shows the word on the lock screen wallpaper, in a pinned notification, or both
- You choose how many times a day the word changes
- Reads words aloud with the text-to-speech engine on your phone
- Word groups: A2, B1, B2 and 1000 common words, plus your own words
- No internet permission, no ads, no tracking

## Made with AI

The code of this app was written with Claude, an AI assistant by Anthropic, at the request of the author. The A2 list, the definitions and the example sentences were also written with AI help.

## Build

You need JDK 17, the Android SDK and Gradle 8.11.1.

```
gradle assembleRelease
```

Without a signing key, the APK is built unsigned. To sign it, set `SIGNING_KEY_FILE` and `SIGNING_PASSWORD`.

## License

Glance English is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE).

SPDX-License-Identifier: GPL-3.0-or-later
