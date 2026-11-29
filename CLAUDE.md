# Bravia Launcher

Personal smart home launcher for Sony Bravia 4K (Android 9).

## Target Device

- Sony Bravia 4K TV, Android 9
- ADB address: `192.168.68.70:5555`
- Connect: `adb connect 192.168.68.70:5555`

## Deploy

```sh
# Build + install (requires Java)
./gradlew installDebug

# Install existing APK directly
adb -s 192.168.68.70:5555 install -r app/build/outputs/apk/debug/app-debug.apk
```

## Notes

- Single-user personal project, no multi-user concerns
- Leanback library for TV UI
- Min SDK 28 (Android 9)
