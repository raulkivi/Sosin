# 18 Send GPS location

## Summary

One tap on **Add my location** on the Send tab puts the phone's current position into the message,
ready to be sent like any other text.

## Behaviour

- The position is written as hemisphere letter and decimal degrees with four decimals (about 11 m):
  `N59.4370 E24.7535`. South and west are the letters `S` and `W`, never a minus sign, and the decimal
  separator is always a point. Every character has a Morse code, and the text can be typed into any map app.
- It is added after what is already written, separated by a space; an empty message becomes just the position.
  Sending it takes roughly 35–40 seconds at the default 10 words per minute.
- The first tap asks for the location permission. An approximate-only permission is accepted.
  If it is refused, the reason and an "Open app settings" button are shown.
- While the position is being found the button reads "Finding location…" and cannot be tapped again.
- The position is one fresh reading from the best provider that is switched on (fused, then GPS, then network).
  If none arrives within 30 seconds, or location is switched off, a message says so and the text is left as it was.
- If the position does not fit into the 250 characters, it is not added (rather than cut) and a message says so.
- Stopping, switching tabs or opening Settings also ends the search for the position.
- The location is read only when the button is tapped. It is not tracked, and it is stored only as part of a
  message in the history once that message is sent.

## Implementation

| Responsibility | Code |
|---|---|
| Position value, range check | [`GeoPosition`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Location.kt#L7) |
| Writing a position as text | [`LocationText.format`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Location.kt#L22) |
| Where the position comes from (interface) | [`LocationSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/location/LocationSource.kt#L12) |
| Android location service | [`SystemLocationSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/location/LocationSource.kt#L21) |
| Asking, time limit, adding to the message, problems | [`SendViewModel.addLocation`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L65), [`LocationProblem`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L24), [`SendViewModel.LOCATION_TIMEOUT_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L129) |
| Button, permission request, problem texts | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L67) |
| Wiring | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L40) |
| Permissions | `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |

## Tests

- [`LocationTextTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/LocationTextTest.kt) – format, hemispheres,
  rounding, zero, decimal point in an Estonian locale, every character has a Morse code, invalid positions.
- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – adding to an empty and
  to a written message, busy state, no position, failing service, time limit, no room, problems clearing, stop.
- [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt) – one tap with the permission
  granted fills the message; without the permission nothing is added.

## Changing this feature

- **Another format** (degrees and minutes, a grid reference, a locator code): change `LocationText.format` and its test.
  Check that every character has a Morse code and compare the sending time.
- **More or fewer decimals:** `SCALE` in `LocationText`.
- **Another source** (for example Google Play services): implement `LocationSource` and swap it in `MainActivity`.
- **Reading a received position:** the receiving side shows it as text; opening it in a map would be a new feature
  on the Receive tab.

## Known limits

- Not tried on a phone: how fast a position arrives and the permission dialogs are unverified.
- Indoors a satellite position can take longer than the 30 second limit; the fused provider usually answers sooner.
- No accuracy or altitude is included, and nothing shows how exact the reading was.
- A received position is plain text; it is not recognised or shown on a map.
