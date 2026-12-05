# TuxunSentry — USB哨兵

Free and open source USB security guard for Android. GPLv3.

Every time you plug in a USB cable, this app checks the port first:
charging-only passes silently, anything that wants to transfer files
must be confirmed by you in a floating window, and a charger that
pretends to be a charger while asking for data, a fake keyboard, or a
fake network card is flagged red as suspicious. Refusing switches the
phone back to charging-only. OTG devices (flash drives, keyboards,
mice and anything else) are identified the same way.

What this app cannot do, stated honestly: a third-party app cannot
block USB at the hardware level — the USB mode belongs to the system.
Newer Android defaults to charging-only when plugged in, so the guard
works by detecting a mode change within a second, asking you, and
switching back to charging-only for you (via the accessibility
service, or by opening the system USB page when the automatic tap
fails). No internet permission, no location, no file content is read.

- Package: `com.tuxunsentry.android`
- Language: Simplified Chinese + English, follows the system
- UI: Jetpack Compose + Material 3 Expressive
- Signing: test builds use the committed throwaway key
  (`tools/test-signing.keystore`, alias `tuxuntest`)
