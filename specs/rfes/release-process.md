# Release Process

## Summary

Git-tag-driven APK release pipeline. Pushing a semver tag (e.g. `v0.1.1`) triggers a GitHub Actions workflow that derives the version from the tag, builds a signed release APK, and publishes it to GitHub Releases.

## Motivation

The app had no release pipeline. Builds were signed with the debug keystore and there was no versioning workflow or CI/CD. This change establishes a production-ready, low-friction release process with a single command to ship.

## Version Strategy

- `versionName` = tag with `v` prefix stripped (e.g. `v0.1.1` → `"0.1.1"`)
- `versionCode` = `major * 10000 + minor * 100 + patch` (e.g. `v1.2.3` → `10203`)
- Local/dev builds without a tag fall back to `versionName = "0.0.0-dev"`, `versionCode = 1`

The versionCode scheme is strictly increasing for monotonically increasing semver tags and supports up to `v2147.99.99`.

## Signing

Release signing credentials are stored as GitHub Secrets and injected as environment variables at build time. A gitignored `keystore.properties` file provides the same credentials for local release builds.

**Required GitHub Secrets:**

| Secret | Description |
|---|---|
| `KEYSTORE_BASE64` | Base64-encoded `.keystore` file |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

**One-time setup:**
```bash
keytool -genkeypair -v -keystore levana-release.keystore -alias levana \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -i levana-release.keystore | pbcopy
```
Store the `.keystore` file securely offline (not in the repo).

## Release Workflow

When the owner asks for a release, the coordinator:

1. **Checks the store listing** (`specs/STORE_LISTING.md`, "Keeping it current"). It lists
   the tasks merged since the previous tag that carry the `store-listing` label, skims the
   commits, and regenerates only the affected screenshots (`scripts/store-screenshots.sh 2,5`).
   It drafts any store-text change.
2. **Drafts the changelog** in
   `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`
   (e.g. `v0.4.3` → `403.txt`): plain text, at most 500 characters, user-facing changes
   only, based on what was actually merged since the previous tag. F-Droid shows it for the
   version, it becomes the GitHub release notes, and Play shows it as "What's new"
   (no promotional wording, per Play's rules).
3. **Asks the owner to approve** the changelog, the before/after screenshots and any text
   change, in one message. Nothing under `fastlane/` is committed without that approval.
4. Commits what was approved to `master` (`git restore` the rest) and pushes.
5. Tags that commit and pushes the tag:

```bash
git tag v0.1.1
git push origin v0.1.1
```

GitHub Actions runs the CI checks on the tagged commit, then builds and publishes (see
[CI Gate](#ci-gate)). The workflow checks the changelog
after parsing the tag. If `changelogs/<versionCode>.txt` is missing, empty or longer than
500 characters, it **warns** and carries on: the GitHub release then has only the
generated notes, and Play gets no "What's new". An over-long file is still used on GitHub,
but not sent to Play.

### Store listing upload

Releases never touch the Play listing; the Release workflow uploads only the AAB and its
"What's new". The owner uploads the listing (text and images from
`fastlane/metadata/android/en-US/`, not the changelogs) by hand from a checkout of `master`:

```bash
PLAY_SERVICE_ACCOUNT_JSON_PATH=~/secrets/levana-play.json scripts/upload-store-listing.sh           # dry run
PLAY_SERVICE_ACCOUNT_JSON_PATH=~/secrets/levana-play.json scripts/upload-store-listing.sh --upload  # publish
```

The script wraps fastlane `supply` (pinned version, Ruby >= 3.2, `gem install fastlane -v <version>`;
see the script). The default is a dry run: Google Play validates the edit and nothing is
published. `--upload` asks for a typed confirmation and refuses uncommitted listing changes.
The service-account JSON key stays outside the repo; the account needs permission to edit the
store listing (TASK-58).

supply looks up a release on a track even when it uploads only the listing, so the script
passes the `internal` track and the newest release tag's versionCode (`--version-code`
overrides it). Without them supply defaults to `production`, which has no release, and fails
with "Could not find release for version code ''" (v0.4.4).

The tag `store-listing-published` marks the commit of the last uploaded listing. The script
shows what changed since it, and after a successful upload prints the commands to move it.
A pending listing change is therefore `git diff store-listing-published -- fastlane/metadata/android/en-US`.

## CI Gate

`.github/workflows/ci.yml` runs `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug`, the
same tasks as the local gate in `AGENTS.md`. It runs on every push to `master`, by hand from the
Actions tab (**Run workflow**, or `gh workflow run ci.yml --ref <branch>`), and from `release.yml`.
On failure it uploads the test and lint reports as a `ci-reports-*` artifact.

`release.yml` first calls `ci.yml` on the tagged commit (job **Checks**, no secrets, read-only).
The release job `needs:` it, so if the checks fail nothing is signed, no GitHub Release is
created and nothing is uploaded to Play; the Release run then fails, so `verify-release.yml`
does not run either. If the failure was transient (a dependency download, a flaky test), re-run
the failed jobs of that Release run (`gh run rerun <run-id> --failed`); the release job runs once
the checks pass. Otherwise fix the problem on `master`, delete the tag (`git push origin :refs/tags/vX.Y.Z`
and `git tag -d vX.Y.Z`; nothing was published under it) and tag the fixed commit. Before tagging,
check that the last CI run on `master` is green: `gh run list --workflow ci.yml -L 1`.

Roborazzi screenshot verification (`verifyRoborazziDebug`) is **not** part of CI or the release
gate. The baselines are recorded on macOS, and pixel comparison on Linux runners must not become
the hard part of releasing. CI passes `-Proborazzi.test.record=false -Proborazzi.test.compare=false
-Proborazzi.test.verify=false`, so the screenshot tests still run their composables under
`testDebugUnitTest` but never record or compare an image. Screenshots are verified locally with `verifyRoborazziDebug` (specs/ARCHITECTURE_SPEC.md).

Robolectric downloads its `android-all-instrumented` jars from Maven Central at test time, outside
Gradle, into `~/.m2/repository/org/robolectric`, so the Gradle cache doesn't cover them: the test
SDK (34) and Robolectric's newest SDK (35 in 4.14.1, used to load the app package), about 330 MB.
`ci.yml` caches that directory itself (TASK-74). The key is the Robolectric version from
`gradle/libs.versions.toml` plus a hash of `robolectric.properties` and any `@Config` sdk values.
Once `master` has saved an entry for the current key, tests make no Maven Central requests. Like the Gradle cache, it is written only by a
green run on `master` without an exact hit, and read by every run. A key change (a Robolectric
bump, a new test SDK) restores the previous entry via the `robolectric-` prefix, downloads only
what is missing, and the next green `master` run saves the new key. Branch runs cannot see caches
from other branches, so a branch that changes the key downloads on every run until merged.

All workflows pin actions by commit SHA and run on `ubuntu-26.04`, not `ubuntu-latest`: the
release job and the reproducible rebuild must use the same image, so move them together.
`gradle/actions` stays on v5: from v6 its caching component is proprietary, under separate
terms of use.

## Reproducible Build Check

Every release APK must be reproducible from the tag without the signing key, because F-Droid
publishes our signed APK only after its own unsigned rebuild matches it (TASK-53). After each
successful Release run, `.github/workflows/verify-release.yml` rebuilds the tag with no secrets and
compares it with the published `levana-v<ver>.apk` (`apksigcopier compare --unsigned`). It also
checks the package, versionCode, versionName and the signing certificate SHA-256. On a mismatch,
it uploads a diffoscope report and the release notes get a ❌ line; on success they get a ✅ line.
To re-check any tag, run it from the Actions tab (**Run workflow**, enter the tag). On success it
also uploads `fdroid-version.txt` (`versionCode=…`, `versionName=…`) to the release. That's how
F-Droid's update check learns about the new version (`docs/fdroid/README.md`).

The release workflow pins the JDK (Temurin 17.0.21+9), and both workflows must stay on the same
one. Without a keystore, `assembleRelease` produces an unsigned APK; use
`-Plevana.debugSignRelease=true` to sign a local release build with the debug key. Details,
manual verification and key backup: `docs/fdroid/README.md`.

## Store Metadata

`fastlane/metadata/android/en-US/` holds the store listing in Fastlane layout, which
F-Droid reads from the tagged source: `title.txt` (≤ 50 chars), `short_description.txt`
(≤ 80), `full_description.txt` (≤ 4000), `images/icon.png`, `images/featureGraphic.png`,
`images/phoneScreenshots/` and `changelogs/`. English only. It is the single source
for both stores: Play's listing is uploaded from it by hand (see above). What the screenshots show,
how to regenerate them and the approval rules are in `specs/STORE_LISTING.md`.

## Files Changed

- `app/build.gradle.kts` — version from env vars; release signing config
- `.gitignore` — ignore `keystore.properties` and `*.keystore`
- `.github/workflows/ci.yml` — build, unit tests and lint on `master` pushes and release tags
- `.github/workflows/release.yml` — release workflow (CI gate, changelog and certificate checks, Play "What's new")
- `scripts/upload-store-listing.sh` — manual Play listing upload
- `.github/workflows/verify-release.yml` — secret-free reproducible-build check
- `docs/fdroid/README.md` — reproducible build, manual verification, key backup
- `fastlane/metadata/android/en-US/` — store metadata and per-version changelogs

## Future Extensions

- **Play Store (AAB)**: Add `bundleRelease` step; same env vars apply
- **F-Droid**: tag-based versioning is compatible; per-version changelogs are enforced (TASK-53)
