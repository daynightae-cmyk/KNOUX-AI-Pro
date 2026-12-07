# KNOUX AI — Play Console release package

This folder is the staging area for the Google Play submission of
`com.knoux.ai`. It is committed so a submission can be reproduced and
reviewed; it is **not** the upload script.

## Contents

| Path | What it is |
| --- | --- |
| `metadata.json` | The single source of truth for package name, version, listing content, permissions, pricing and distribution. |
| `listings/ar/` | Arabic store listing and privacy policy. |
| `listings/en/` | English store listing and privacy policy. |
| `screenshots/phone/` | The eight phone screenshots Play Console requires. |

## Screenshots

The phone screenshots are real device captures, not renders. They come from
the PHOENIX convergence session of 29 Nov 2026 on a Samsung SM-A025F
(Android 13, 360dp) and were taken from the same session in one pass:

`K:\_knoux_recovery\2026-11-29_phoenix\family_test\final_*.png`

The routes are `home`, `deepscan`, `smartclean`, `storage`, `privacy`,
`battery`, `duplicates` and `residue`.

`SCREENSHOT_VERIFICATION.md` at the repository root names the earlier
`compact\PHONE_*.png` set of the same session. Both sets show the same
PHOENIX home — three rows of five tiles, right to left, with the ecosystem
row under its gold edge — and differ only in the live storage readings and
the capture minute. The `family_test` set was taken later and is the one
shipped here, because all eight routes come from one coherent pass.

**Tablet screenshots are still outstanding.** No tablet-width capture of this
build exists on this machine, so the metadata deliberately lists only the
phone set. Tablet captures must be taken on a tablet before the submission is
sent; the `screenshots/tablet/` folder is intentionally left empty rather than
filled with phone captures that would misrepresent the layout.

## Signing material is NOT in this folder

The upload keystore (`knoux-release.jks`) and its passwords are **local only**
and never enter the repository:

- `knoux-release.jks` is ignored by the `*.jks` rule in `.gitignore`.
- The store and key passwords live in `keystore.properties` at the repository
  root, which is ignored by name.
- `metadata.json` records only the **public** identity of the key — file name,
  alias and the certificate fingerprints — so a reviewer can verify which key
  signed a build without any secret leaving the machine.

`assembleRelease` attaches the **release** signing config only when the
gitignored `keystore.properties` exists — i.e. on the owner's machine. There it
produces a signed APK; on a clean checkout or CI that file is absent, so the same
task produces `app-release-unsigned.apk` and CI still builds and verifies the
release variant without any secret. The key in this folder is never committed and
never used by CI.

Signing the staged, unsigned APK by hand (optional, if not using the Gradle
signing config):

```
apksigner sign --ks knoux-release.jks --ks-key-alias knoux-release \
  --out KNOUX-AI-1.0.0-release.apk app-release-unsigned.apk
```

`apksigner` asks for the keystore and key passwords interactively (or reads
them from `--ks-pass`/`--key-pass`), so nothing needs to be pasted here, and
`keystore.properties` stays the only place they are written down.
