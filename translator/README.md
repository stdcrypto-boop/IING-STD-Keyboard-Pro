# IING-STD Translate Offline

This separate APK runs Google ML Kit Translation. The keyboard remains GPL-3.0
and does not link against ML Kit. The companion service source is Apache-2.0.
ML Kit and its language models are governed by Google's terms.

Install both APKs from the same release. Place the cursor in a chat field,
tap **Translate**, and type in the source field above the keys. Pick the source
and target languages in the toolbar. The selected models download automatically
over Wi-Fi or mobile data when needed and stay available offline in the companion.
Translation updates a single draft in the chat field. Tap **×** to finish the
draft and return to normal typing. Android 6 or later is needed for the companion.

The service accepts an explicit Android Messenger binding protected by a
signature-level permission. Command 1 downloads models using `from` and `to`
language tags only. Command 2 translates the source draft in the optional
`text` slot, required for that command. Responses use `what=1` for success
and `what=0` for failure, with the result in `text` when available. Each
request supplies its own reply Messenger. The service never logs or persists
the input or result. ML Kit processes text locally. The SDK can contact Google
for models, updates and usage metrics. See the [ML Kit privacy terms](https://developers.google.com/ml-kit/terms).

The keyboard's existing backup and clipboard options are independent of
the translator. Moving the chat cursor or leaving the editor closes the panel.

THIS SERVICE MAY CONTAIN TRANSLATIONS POWERED BY GOOGLE. GOOGLE DISCLAIMS ALL
WARRANTIES RELATED TO THE TRANSLATIONS, EXPRESS OR IMPLIED, INCLUDING ANY
WARRANTIES OF ACCURACY, RELIABILITY, AND ANY IMPLIED WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.

The attribution badge in the keyboard is Google's `png/color-regular.png`
asset from its [attribution archive](https://docs.cloud.google.com/translate/attribution).
Google retains the rights to its trademarks.
