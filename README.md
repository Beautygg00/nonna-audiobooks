<p align="center">
  <img src="art/logo.svg" width="150" alt="Logo: a grandma with headphones, her glasses are a green play button and a red stop button">
</p>

<h1 align="center">Nonna Audiobooks</h1>

<p align="center"><b>An audiobook player my grandma can use without seeing the screen well.</b></p>

<p align="center">
  <img src="art/hero.png" alt="A tablet on a kitchen table showing the app: the book title and three huge buttons">
</p>

I made this for my nonna. She sees very little, she has always loved books, and now she listens to them.

The trouble was never the books, it was everything around them. One wrong tap and she was out of the app, or inside a different one, with her place in the story gone.

So I turned a tablet into a thing that does only this. She turns it on, her book is there, she taps the green button.

## What it does

| Choosing a book | Listening |
|:---:|:---:|
| <img src="art/choose-a-book.png" alt="Book title and progress, a green ASCOLTA (listen) button, yellow PRIMA (previous) and DOPO (next) buttons"> | <img src="art/listening.png" alt="A red FERMA (stop) button filling most of the screen, a blue INDIETRO (back) button and a yellow ALTRI LIBRI (other books) button"> |

- **Huge buttons.** Each one has its own colour, shape and fixed place. Nothing to swipe.
- **It talks.** It reads out the titles, says where she left off and tells her when the book has stopped.
- **It keeps her place.** Every book resumes where she stopped, a few seconds earlier so she can pick up the thread.
- **There is no way out by accident.** The tablet can be locked to this one app, even after a restart.
- **It forgives double taps.** A nervous second tap is ignored.
- **It works offline.** No account, no ads, and the app doesn't have internet permission.

The app speaks and reads **Italian only**, because nonna does.

## Use it yourself

You need an Android tablet, a USB cable, and a computer with macOS or Linux and the [Android platform tools](https://developer.android.com/tools/releases/platform-tools).

**1. Get the app.** Download this project, then put [`audiolibri.apk`](https://github.com/Beautygg00/nonna-audiobooks/releases/latest/download/audiolibri.apk) in its folder:

```bash
git clone https://github.com/Beautygg00/nonna-audiobooks.git
cd nonna-audiobooks
curl -LO https://github.com/Beautygg00/nonna-audiobooks/releases/latest/download/audiolibri.apk
```

The scripts look for `platform-tools` inside `~/Library/Android/sdk`. If yours is elsewhere, set `ANDROID_HOME` to the folder that contains it.

<details>
<summary>Prefer to build it yourself?</summary>

With JDK 21 and the Android SDK installed, run `./gradlew assembleOpenSourceRelease`. The install script picks up your build. An app you built can't update one installed from the release, because they are signed with different keys.

</details>

**2. Install it.** Turn on USB debugging on the tablet, plug it in, then:

```bash
./strumenti/installa.sh
```

**3. Add the books.** One folder per book. The folder name is the title the app reads out.

```bash
./strumenti/carica-libri.sh "/path/to/Pinocchio" "/path/to/Piccole donne"
```

No books are included. [LibriVox](https://librivox.org) has plenty of free ones.

**4. Finish on the tablet.** Connect it to Wi-Fi once so Android can download the Italian voice, then pick the `Audiolibri` folder in the app.

**5. Lock the tablet to the app** (optional). Do this on a tablet with no Google account on it, or Android will refuse:

```bash
./strumenti/installa.sh blocca
```

To open the settings, hold the top right corner of the book screen for 5 seconds. It's invisible on purpose. You can remove the lock from there.

<details>
<summary><b>Want it in another language?</b></summary>

Translate `app/src/main/res/values/strings.xml` and `base/src/main/res/values/strings.xml`, then change `Locale.ITALY` in `base/src/main/java/com/studio4plus/homerplayer2/base/LocaleProvider.kt`. The chapter names it recognises are in `SpokenPhrases.kt`.

</details>

## Built on Homer Player

This is a fork of [**Homer Player 2**](https://github.com/msimonides/homerplayer2) by Marcin Simonides, an open source audiobook player for visually impaired seniors. The playback engine and much of the app are his work. I redid the main screens and the voice in Italian, simplified the controls and moved the tablet lock into the app.

If you want something ready to install, in more languages and still maintained, [go for the original](https://msimonides.github.io/homerplayer2).

## License

[MIT](LICENSE), same as Homer Player 2.
