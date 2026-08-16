# UPI Shield Keyboard

An Android keyboard that scans what you type and warns you when a message looks
like a UPI scam — before you send money or share details.

Built in my 2nd year of B.Tech to learn how Android input methods work under
the hood. It's a working prototype, not a finished product.

## Why

UPI scams usually play out inside a chat or payment note — someone types a
transfer to a handle they were tricked into trusting. A keyboard sees that text
before any app does, so it seemed like the right place to catch it.

## What it does

- Runs as a custom keyboard (an Android InputMethodService), so it works across
  apps, not just one.
- Scans typed text for UPI patterns as you go — the word "upi", known handle
  formats, transaction amounts, and common scam words like "refund" or "kyc".
- Scores the risk and shows a colored banner above the keys: amber for caution,
  red for high risk, with the reasons listed out.
- Skips the scan entirely on password and PIN fields — it checks the field's
  input type and backs off, so it never reads anything sensitive.
- Logs flagged events locally, storing only a short truncated snippet (120
  chars) instead of the full message.

## How it's put together

- `UPIShieldIME.kt` — the keyboard service. Handles key input and decides when
  to run a check.
- `ThreatDetectorEngine.kt` — the detection logic, kept as plain Kotlin with no
  Android dependencies so it can be unit tested on its own.
- `ShieldLogger.kt` — writes flagged events to a local file.

Detection runs off the main thread with Kotlin coroutines so typing stays<img width="414" height="876" alt="Screenshot 2026-08-16 230153" src="https://github.com/user-attachments/assets/05b84c19-4292-4a7e-b9e7-33e4c9fc8f32" />

responsive.

## Current state / limitations

- The keyboard layout is minimal (Q/W/E only) — the focus was the detection
  side, not a full QWERTY.
- Detection is rule and regex based, so it catches obvious patterns but not
  cleverly obfuscated handles or context that needs real understanding.
- [one thing you'd do next — e.g. full keyboard layout, smarter matching]

## Running it

Open in Android Studio and run on an emulator or device. Then enable
"UPI Shield Keyboard" under Settings > Languages & input and switch to it in
any text field.

## Screenshots
<img width="414" height="876" alt="image" src="https://github.com/user-attachments/assets/77bb4898-cad1-45f5-8997-f0ded4631191" />
