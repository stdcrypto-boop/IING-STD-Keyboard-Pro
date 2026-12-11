# IING-STD Translate Offline

This separate APK runs Google ML Kit Translation. The keyboard remains GPL-3.0
and does not link against ML Kit. The companion service source is Apache-2.0.
ML Kit and its language models are governed by Google's terms.

Install both APKs from the same release. Select text in an editor and tap
**Translate** on the keyboard. Choose the source and target languages. The
first time, tap **Unduh model lewat Wi-Fi** and wait for the models to become
ready. Tap **Translate with Google** to preview, then **Masukkan hasil** to
replace the selection. No translation UI appears in Termux, passwords or
editors that request no personalized learning. Android 6 or later is needed
for the companion APK.

The service accepts an explicit Android Messenger binding protected by a
signature-level permission. Command 1 downloads models using `from` and `to`
language tags only. Command 2 translates a selected string in the optional
`text` slot, required for that command. Responses use `what=1` for success
and `what=0` for failure, with the result in `text` when available. Each
request supplies its own reply Messenger. The service never logs or persists
the input or result. ML Kit processes text locally. The SDK can contact Google
for models, updates and usage metrics. See the [ML Kit privacy terms](https://developers.google.com/ml-kit/terms).

The keyboard's existing backup and clipboard options are independent of
the translator. Changing the selection or leaving the editor closes the panel.

The attribution badge in the keyboard is Google's `png/color-regular.png`
asset from its [attribution archive](https://docs.cloud.google.com/translate/attribution).
Google retains the rights to its trademarks.
