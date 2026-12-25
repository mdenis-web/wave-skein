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

## Legal documents

`docs/legal/` holds the published terms of use, privacy policy and copyright policy. They must always describe what the app really does.

Check them, and the disclaimer in string resources, in every change that affects:

- data the app stores, backs up, exports or sends;
- servers it connects to, permissions, or libraries that collect data;
- the error report, hiding stations, the age mark, or names of buttons that the documents mention;
- features the documents describe or rule out, such as recording, accounts, ads, analytics or payments.

When a document needs a change:

- edit the English and Russian versions together, in the same pull request as the code;
- update the effective date in both;
- if the change needs a new consent, raise `TEXT_VERSION` in `DataStoreDisclaimerRepository`;
- say in the pull request what changed in the documents, so that the owner can review the wording.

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
