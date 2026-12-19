# GFN Queue Overlay

An Android app written in Kotlin with a small overlay on top of **GeForce NOW**. It displays queue position, estimated wait time (ETA), server location, and distance from Poland.

Application package name: **`pl.xadix0wy.gfnqueue`**.

![Screenshot of the GFN Queue Overlay app](telefon-screen.png)

## Authorship

The app was written entirely by **Mistral 5 Nano**.

## Features

- General regions: Europe, Americas, and Asia, plus individual country selection;
- Automatic detection of the user's country, with a fallback based on the phone's region;
- For general regions, selection of the fastest server based on ETA;
- When queues are similar, preference for a server closer to Poland;
- Location names instead of server identifiers, including differentiation between France 1 and France 2;
- Geographic distance from Warsaw;
- Overlay only in GeForce NOW;
- Automatic hiding during queue waits, loading, and gameplay streams;
- Background service operation and automatic overlay enabling after setup;
- Data refresh every **90 seconds (1.5 minutes)** and an immediate fetch when the overlay is shown;
- Manual overlay hiding and showing;
- Polish and English with automatic detection and manual selection.

## Requirements

- Android 8.0 or newer (minSdk 26);
- Android 15 and targetSdk 35 for the latest security features;
- An internet connection to download data from PrintedWaste.

## Building

```bash
cd ~/GFNQueueOverlay
bash build.sh
```

Build output:

```text
~/GFNQueueOverlay/GFNQueueOverlay-debug.apk
```

The `build.sh` script uses tools stored in `~/.cache/pauza`:

- JDK 17,
- Gradle 8.9,
- Android SDK 35.

You can also open the project in Android Studio and build it with Gradle.

## Installation through Android Debug Bridge

Example for a phone with serial number `ZT322QT8PF`:

```bash
cd ~/GFNQueueOverlay
adb -s ZT322QT8PF install -r GFNQueueOverlay-debug.apk
```

If only one phone is connected, the `-s` parameter can be omitted.

**Important:** `pl.xadix0wy.gfnqueue` is a new package name. Installing it is not an update of the older app with the package `pl.prywatna.gfnqueue`.

## First-time setup

1. Install and open the **GFN Queue** app.
2. Tap **Allow overlay** to open the system **Display over other apps** screen and grant permission.
3. Enable the **GFN Queue** service in **Accessibility settings**.
4. The app automatically detects your country. You can change it manually using the region drop-down list; manual selection disables automatic overriding.
5. Optionally select a language and open **GeForce NOW**.

After granting both permissions, the overlay starts automatically. If it was previously hidden manually, use the **Show overlay** button.

## Usage

- The overlay appears only when GeForce NOW is in the foreground.
- It disappears when you leave GFN, during queue waits, loading, and gameplay streams.
- Data refreshes every 90 seconds. GFN events do not trigger more frequent downloads.
- The **Hide** button manually disables the overlay and prevents it from being automatically re-enabled.
- The **Show overlay** button re-enables it.

### Language

The **System** option uses Polish when the phone's language is `pl`. In all other cases, English is used. You can also manually select **Polish** or **English**. The change applies to the main screen and the overlay.

## Data and server selection

Data comes from the following public API address:

```text
https://api.printedwaste.com/gfn/queue/
```

The app ignores entries older than 30 minutes. General regions select the server with the shortest ETA, then consider queue length and distance. Country-specific options select the shortest queue and, when the difference is small, prefer a shorter distance from Poland.

## Debugging

```bash
adb -s ZT322QT8PF logcat -c
adb -s ZT322QT8PF logcat | grep -E 'GFNQueue|gfnqueue|AndroidRuntime'
```

The overlay service's log tag is `GFNQueueDebug`.

## Privacy and permissions

- `INTERNET` — downloading queue data.
- `SYSTEM_ALERT_WINDOW` — displaying the overlay over other apps.
- Accessibility service — detecting the foreground app and GFN status labels.
- Country detection uses `https://ipwho.is/`. If the service does not respond, the phone's region is used instead.

The app analyzes labels, descriptions, and view identifiers. **It does not read game content** and does not interfere with gameplay.

GeForce NOW and its logo belong to NVIDIA. This app is not a product of, or service by, NVIDIA.
