# GUDDU Remote

Android app that sends live voice commands from a phone to **JARVIS** running on a PC,
over the same Wi-Fi. The APK is built automatically by GitHub Actions and attached to
each Release.

- `android/` — the Android app (Kotlin).
- `.github/workflows/build.yml` — builds the debug APK on every push and publishes it to Releases.

## How it works
1. JARVIS on the PC runs a small local server (port 8787) with a 6-digit PIN.
2. The phone app keeps the mic open and POSTs each recognised sentence to the PC.
3. JARVIS runs it exactly like a typed command.
