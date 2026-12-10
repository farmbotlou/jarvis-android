# Chess AI for Android

A separate native Android chess app added alongside the existing JARVIS app. It uses Chesslib for legal chess rules and Stockfish 19 for full-strength move selection.

## Features

- Human plays White; Stockfish plays Black.
- Legal chess moves, including castling, en passant, and promotion.
- Stockfish 19 runs locally on the Android device through UCI.
- Four-second search per move, two engine threads, 128 MB hash.
- Undo and restart.
- No account or paid AI API.

## Build from a phone

This repository already has a GitHub Actions Android build. The separate workflow is `.github/workflows/chess-build.yml`.

1. Open this repository on GitHub in your phone browser.
2. Open **Actions**.
3. Select **Build Chess AI APK**.
4. Tap **Run workflow** and confirm.
5. Wait for the run to finish with a green check.
6. Open the completed run, scroll to **Artifacts**, and download **chess-ai-debug-apk**.
7. Open the ZIP on your Android phone, extract `app-debug.apk`, then tap it to install. Android may ask you to allow installs from the browser or file manager you used.

The workflow downloads the official Stockfish source at tag `sf_19`, builds the ARM64 Android engine with the Android NDK, and packages it into the APK. A modern Android phone with an ARM64 processor is required for this build.

## Engine strength and device load

Stockfish is a top-level chess engine and is substantially stronger than human grandmasters when given enough search time. Actual move quality and response time depend on the phone's CPU, cooling, and available memory. Four-second searches are a practical mobile setting, not a guarantee of tournament-level analysis in every position. Engine calculations can use battery and warm the phone.

## Open-source notices

- Stockfish 19 is licensed under GNU GPL version 3. The exact source used by the build is the official `sf_19` tag: https://github.com/official-stockfish/Stockfish/tree/sf_19
- Stockfish license: https://github.com/official-stockfish/Stockfish/blob/sf_19/Copying.txt
- Stockfish authors: https://github.com/official-stockfish/Stockfish/blob/sf_19/AUTHORS
- Chesslib 1.3.7 is Apache-2.0: https://github.com/bhlangonijr/chesslib

The build places Stockfish's full GPL license in the app assets at `stockfish/COPYING.txt` and records the source tag in `stockfish/SOURCE.txt`.
