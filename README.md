# iperf3 client for Android

Measures network speed against any iperf3 server, with a modern Material 3 Expressive interface.

<p>
  <img src="docs/screenshots/setup.png" width="19%" alt="Test setup">
  <img src="docs/screenshots/running.png" width="19%" alt="Two-way test in progress">
  <img src="docs/screenshots/result.png" width="19%" alt="Test result">
  <img src="docs/screenshots/history.png" width="19%" alt="Test history">
  <img src="docs/screenshots/light.png" width="19%" alt="Settings in the light theme">
</p>

## Features

- TCP and UDP tests: download, upload or one after the other, with up to 16 parallel streams
- Live speed gauge and chart
- Peak, transferred data, retransmits, jitter and packet loss
- Finds iperf3 servers on your local network
- Test history, saved servers and a choice of public servers around the world
- Advanced options: UDP bitrate, window size, segment size, congestion control, warm-up and IP version
- Light, dark and pure black themes, with optional wallpaper colours

Requires Android 14 or newer. The app is a client only, and does not support servers that need an iperf3 login.

## Building

Open the project in Android Studio, or run:

```sh
./gradlew assembleDebug
```

The build needs the Android NDK and CMake, since it compiles iperf3 from source. Run the unit tests with `./gradlew testDebugUnitTest`.

## How it works

The app bundles the original iperf 3.22.2, runs it as a separate process and reads its JSON output. A fatal error in iperf3 therefore cannot take the app down with it.

Android asks for local network access the first time you test a server on your own network.

## Third-party code

iperf3 is in `app/src/main/cpp/third_party/iperf-3.22.2`, unmodified, under its own [licence](app/src/main/cpp/third_party/iperf-3.22.2/LICENSE). This project is not affiliated with the iperf3 authors.
