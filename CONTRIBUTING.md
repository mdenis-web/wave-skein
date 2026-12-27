# Contributing to WaveSkein

Thank you for your help. Everyone here follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## Report a problem or suggest an idea

- Search the [issues](https://github.com/mdenis-web/wave-skein/issues) first, then open a new one from a template.
- Report a security problem privately, see [SECURITY.md](SECURITY.md).
- Wrong name, address or picture of a station: correct it in [Radio Browser](https://www.radio-browser.info/). The app takes all stations from there.
- Rights holders: see the [Copyright Policy](https://mdenis-web.github.io/wave-skein/legal/copyright-policy.en).

Issues are public. Do not post personal data, keys or passwords there.

## Change the code

1. For a large change, open an issue first, so that we can agree on it.
2. Fork the repository and create a branch from `master`, for example `feature/sleep-timer`.
3. Build the app as described in the [README](README.md#build).
4. Follow the rules in [AGENTS.md](AGENTS.md). They are for people as well as for AI agents: commit messages, architecture, accessibility, legal documents.
5. Install the Git hooks and run the checks:

   ```bash
   lefthook install
   ./gradlew detekt ktlintCheck lintDebug testDebugUnitTest assembleDebug
   ```

6. Open a pull request and fill in its template.

Add a test for new behavior and for every fixed bug, if it is possible.

## License

Your contribution is licensed under [GPL-3.0](LICENSE), like the rest of the project.
