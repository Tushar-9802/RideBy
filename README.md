# RideBy

An Android companion app for the Honda CB350 H'ness. It connects to the bike over Bluetooth and lets you use maps, calls, messages, music, volume and the phone camera from the handlebar buttons.

<p>
  <img src="docs/screenshots/riding.png" width="220" alt="Turn guidance">
  <img src="docs/screenshots/riding-light.png" width="220" alt="Turn guidance in light mode">
  <img src="docs/screenshots/volume.png" width="220" alt="Volume in light mode">
  <img src="docs/screenshots/connect.png" width="220" alt="Connect screen">
</p>

The route shown is made up. Light mode is in Settings.

## Status

Personal project, work in progress. Pairing, buttons and reconnect work on a Galaxy S25 (Android 17) against a simulated bike. RideBy has not been tested on a real bike yet.

## Handlebar buttons

| Screen | Up | Down | Enter | Back |
|---|---|---|---|---|
| Home | Previous item | Next item | Open | |
| Maps | Previous place | Next place | Start | Go back |
| Maps, during guidance | Previous row | Next row | Music, Calls, Petrol pump or Open Maps | Go back |
| Music | Previous track | Next track | Play or pause | Go back |
| Volume | Louder | Quieter | | Go back |
| Camera | Flip camera | Photo or video | Take photo, start or stop video | Go back |
| Incoming call | | | Answer | Decline |

Up and Down act at once, except on Camera and Music. Those two wait about half a second for a second press:

| Screen | Up twice | Down twice |
|---|---|---|
| Camera | Zoom in | Zoom out |
| Music | Volume up | Volume down |

While the camera records, Up and Down zoom, Enter and Back stay with the camera, and calls wait until you stop.

Photos are saved in `Pictures/RideBy` and videos in `Movies/RideBy`.

## Build

You need JDK 17 or newer and the Android SDK (API 36).

```sh
git clone https://github.com/Tushar-9802/RideBy.git
cd RideBy
./gradlew :app:installDebug
```

In the app, allow Nearby devices, switch the bike on and tap **Scan for Bike**. After the first pairing it reconnects by itself.

## Try it without a bike

On a Windows PC with Bluetooth and [uv](https://docs.astral.sh/uv/), this makes the PC act as the bike:

```sh
uv run tools/fake_bike.py
```

Use the arrow keys for Up and Down, Enter for Enter, and Backspace for Back.

With a debug build and `adb`, you can also send one key without Bluetooth (1 Up, 2 Down, 3 Back, 4 Enter):

```sh
adb shell am broadcast -n com.hnesslink/.DebugKeyReceiver --ei code 4
```

## Code map

Everything is under `app/src/main/java/com/hnesslink/`.

| Path | What it does |
|---|---|
| `ble/BikeBleManager.kt` | Scan, connect, reconnect |
| `SabProtocol.kt`, `Protocol.kt` | Bike handshake and message format |
| `ble/MediaButtonHandler.kt` | Turns button presses into actions |
| `ui/HnessViewModel.kt` | App state and which screen gets each key |
| `ui/` | Screens and theme |
| `nav/` | Reads turns from map app notifications |
| `ride/` | Trip recording |

Run the tests with `./gradlew :app:testDebugUnitTest`.

## Privacy

No accounts, analytics or crash reporting. Trips stay on the phone. Map tiles, weather and place names come from online services, and the **Network access** switch in Settings turns them off.

## Credits

RideBy is based on [HnessLink](https://github.com/rvnrootx/hness-link) by **rvnrootx**, who worked out the bike connection and built the original app. Thank you for the inspiration and the working code.

## License

MIT, see [LICENSE](LICENSE). The Victor Mono font is under the [SIL Open Font License](licenses/VictorMono-OFL.txt). RideBy is not made by or connected to Honda. Honda, H'ness and RoadSync are trademarks of their owner.
