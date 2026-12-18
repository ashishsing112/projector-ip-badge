# Projector IP badge

Shows a small "Phone Remote IP 192.168.x.x:5555" tag in the top-right corner of an Android TV projector's home screen, so you always know the address to type into [Phone Remote](https://github.com/ashishsing112/phone-remote). It hides as soon as any app opens and updates itself when the address changes.

It runs as an accessibility service, because Android keeps those running and restarts them. It only checks which app is in front and never reads what's on screen.

Built for a HiSilicon Hi3751V350 projector (1 GB RAM). Its memory manager force-stops background apps that aren't on a protected list. A force-stop also switches accessibility services off. To survive that, the app runs under the process name `com.android.webview`, which is on that list. See the comments in `AndroidManifest.xml`.

## Build

Needs Java 17, Python 3 with Pillow, and the Android SDK (build tools 35.0.0, platform 35). No Gradle.

```bash
./build.sh
```

## Install

```bash
adb install -r projector-ip.apk
adb shell appops set com.ashish.projectorip GET_USAGE_STATS allow
```

Then switch it on in **Settings → Accessibility → Projector IP badge**, or append `com.ashish.projectorip/com.ashish.projectorip.BadgeService` to `settings secure enabled_accessibility_services`. Each reinstall switches it off again.
