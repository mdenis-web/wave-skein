# WaveSkein: rules for contributors and AI agents

Android app: a directory and player for public internet radio stations.
Kotlin, Jetpack Compose, Hilt. Package `com.waveskein`, minSdk 26.

## Commits

Every commit strictly follows [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<optional scope>): <description>
```

- Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
- The description is in English, in the imperative mood, starts in lower case and has no final period.
- The first line is at most 72 characters long.
- A breaking change is marked with `!` before the colon and a `BREAKING CHANGE:` footer.
- One commit holds one logical change.

```
feat(player): show the current track title
fix(catalog): retry on the next server after a timeout
build: raise compileSdk to 37.2
```

AI agents commit and push only when the user explicitly asks.

## Language

Everything in Git is in English: documents, code, comments, commit messages, pull requests.
The only exceptions are content that makes the app multilingual, such as `values-ru/` and tests for it, and the Russian pages in `docs/`.

## The repository is public

Never commit:

- keys, passwords, tokens, keystores, `local.properties`, `.env`, `google-services.json`;
- the contents of `ia-docs/` or quotes from it;
- IDE settings, build output, logs, personal data.

If a secret has been pushed, revoke it first. Deleting it in a later commit is not enough.

## Project files stay local

Mockups, drafts, reports, notes and other working material are saved as files inside the project folder.
Private ones go to `ia-docs/`, which is not in Git.
AI agents do not create copies in cloud services, such as online artifacts, documents or file sharing, unless the user asks for it in the current message.
Pushing to this repository and publishing releases follow their own rules above.

## Documentation

Every change in the app includes the documents it makes outdated, in the same pull request. Check:

- `README.md`, `ACCESSIBILITY.md`, `CONTRIBUTING.md`, `SECURITY.md` and the pages in `docs/`;
- the release texts in `fastlane/metadata/android/`, in English and Russian: descriptions, the changelog of the next version, and screenshots when the look changes;
- the local plan, release instructions and store texts in `ia-docs/`, if you have this folder. It is not in Git;
- the legal documents, see the next section.

If nothing needs a change, leave the documents alone.

## Legal documents

`docs/legal/` holds the published terms of use, privacy policy and copyright policy. They must always describe what the app really does.

Check them, and the disclaimer in string resources, in every change that affects:

- data the app stores, backs up, exports or sends;
- servers it connects to, permissions, or libraries that collect data;
- the error report, hiding stations, the age mark, or names of buttons that the documents mention;
- features the documents describe or rule out, such as recording, accounts, ads, analytics or payments.

When a document needs a change:

- edit the English and Russian versions together, in the same pull request as the code; the Russian text is the original, the English one is its translation;
- update the effective date in both;
- if the change needs a new consent, raise `TEXT_VERSION` in `DataStoreDisclaimerRepository`;
- say in the pull request what changed in the documents, so that the owner can review the wording.

## Saved data: backup and export

In every change that adds, renames or removes a setting or a field of a saved station, check:

- the Android backup: `backup_rules.xml` and `data_extraction_rules.xml`, always together;
- the exported file: `FavoritesFileFormat` now, and the common file with settings when it appears. Either add the new value to the file, or say in the pull request why it is left out;
- old files still open: a missing value gets its default, an unknown one is ignored. Raise the version of the format only when older apps can no longer read the file. Cover both cases with tests;
- the privacy policy, see "Legal documents".

Consent, the search history and the error log are never exported.

## Every screen is adaptive and accessible

- It works from 320 dp wide, on phones, foldables, tablets and in split screen, in both orientations. Choose the layout by window size, not by device.
- On phones the app stays upright until the user turns on "Turn with the phone" in the settings. Landscape must still work: tablets, unfolded phones and split screen always use it.
- Rotation and resizing keep the entered text, open panels and the place in a list.
- System text at 200% cuts nothing important. Touch targets are at least 48 dp.
- Contrast follows WCAG 2.2 AA: 4.5:1 for text, 3:1 for large text, icons and borders of controls. Color is never the only sign.
- TalkBack reads names, roles, states and errors. Everything works from a keyboard, and focus is visible.
- Moving content stops when animations are removed in the system settings.

Add a new screen or dialog to `AccessibilityTest`, and new colors to `ContrastTest`.

## Architecture

- Layers: `presentation -> domain <- data`. `domain` does not depend on Android or on other layers.
- Library versions live only in `gradle/libs.versions.toml`.
- User-visible text goes to string resources: `values/` in English, `values-ru/` in Russian.
- Log with Timber only. Do not use `Log.*`, `println`, `GlobalScope` or `runBlocking` in app code.

## Checks before a commit

```bash
./gradlew detekt ktlintCheck lintDebug testDebugUnitTest assembleDebug
```

## Git hooks

Install [lefthook](https://lefthook.dev) and [gitleaks](https://github.com/gitleaks/gitleaks), then run once:

```bash
lefthook install
```

The hooks look for secrets, run ktlint and check the commit message. CI repeats these checks. Do not bypass them with `--no-verify`.

## License

The project is licensed under GPL-3.0. Add only dependencies with a compatible license, such as Apache-2.0, MIT or BSD.
