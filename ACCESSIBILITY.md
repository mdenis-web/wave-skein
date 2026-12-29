# Accessibility

WaveSkein should be usable by everyone. We aim for WCAG 2.2 level AA, applied to an Android app. This is a goal, not a certificate: nobody has audited the app independently.

## What the app supports

- TalkBack: names, roles, states and errors are spoken.
- System text up to 200%.
- Contrast of at least 4.5:1 for text and 3:1 for large text, icons and borders of controls, in the light and dark themes.
- Touch targets of at least 48 dp.
- Keyboard control with visible focus.
- The "Remove animations" system setting.
- A voice alert when the radio stops because the internet is lost, so there is no need to look at the screen. It can be turned off.
- Screens from 320 dp wide, both orientations, tablets and split screen. On phones the app stays upright until "Turn with the phone" is turned on in the settings.
- Long station names move in one line. With "Remove animations" they stay still and wrap instead.

Automated tests check contrast and the main screens. See the rules in [AGENTS.md](AGENTS.md).

## Known limitations

- The app has been checked mostly on an emulator. A full check with TalkBack on a real phone is still to be done.
- Station names and track titles come from the directory and the stations, sometimes in another language or with odd characters.
- The look of the playback notification depends on the phone maker.
- Radio broadcasts have no captions or transcripts.

## Report a barrier

Open an [accessibility issue](https://github.com/mdenis-web/wave-skein/issues/new?template=accessibility.yml) or write to waveskein@gmail.com. Tell us the screen, the assistive technology, the phone and the version of Android.
