# UX and UI review

Review of the Sosin user interface against Android best practice and Samsung's One UI layout principles:
the "Signal" design, how the interface meets the principles today, and what is still open.
Items that have been resolved are removed from this document; what they led to is described under
[How the interface meets the principles](#how-the-interface-meets-the-principles).

**Result:** three items are open, all low: checking on a real phone (O-02), a half-folded layout (O-08)
and a repeated list on wide windows (O-09).

**How it was checked:** by reading every screen's code and by rendering the real interface on the JVM
at the size of a typical phone (360 × 780 dp), in light and dark mode, upright and on its side, and at 900 × 800 dp
([`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt)). It has **not**
been tried on a physical phone, so font rendering, the keyboard, animations and TalkBack behaviour are unverified.

## Result

Send, Receive, History and Settings in light mode:

![Send, Receive, History and Settings in light mode](screens.png)

The same in dark mode:

![Send, Receive, History and Settings in dark mode](screens-dark.png)

A phone on its side (tabs at the side) and a wide window (history beside Send):

![Phone on its side and a wide window](screens-wide.png)

Sending SOS, editing quick messages, a message with a position, and undo after a delete:

![States](screens-states.png)

## The "Signal" design

| Part | Decision | Why |
|---|---|---|
| Colours, dark mode | Background `#0B0F14`, cards `#161D27`, text `#F2F5F8`, amber `#FFB020` for signals and main actions, red `#FF5A3C` for SOS only | The app is used mostly at night, where a bright screen blinds. Red is kept for one thing so that it is found at once. |
| Colours, light mode | Background `#F2F4F7`, cards white, text `#0B0F14`; amber as text and outlines is darkened to `#855600`; the Send button and the SOS button keep the same amber and red as in dark mode | A dark screen is hard to read in sunlight. Bright amber cannot be read on white, so only filled buttons keep it. |
| Mode | Follows the phone's light or dark mode; the wallpaper colours are not used | The user has already chosen; an own palette keeps amber and red meaning the same thing everywhere. |
| Contrast, dark | Text on background 17.6:1, muted text 7.9:1 (6.9:1 on cards), amber 10.5:1, text on amber 10.1:1, text on SOS red 6.3:1 | All above the 4.5:1 that WCAG AA asks for. |
| Contrast, light | Text on background 17.4:1, muted text 6.6:1 (7.3:1 on cards), dark amber 5.7:1 (6.3:1 on cards, 5.3:1 on the amber tint), problem text 6.5:1 | All above 4.5:1. |
| Type | Space Grotesk for titles and the message, the phone's font elsewhere | A title face with character, without replacing the font users read body text in. |
| SOS | A full-width red button at the top of Send; one tap, repeats until stopped | It is what the app is for and must not need typing. |
| Morse | Dots and bars instead of typed characters | Readable at a glance; the written code stays available to screen readers. |
| Choices | Tiles with an icon; chosen ones are amber and carry a tick | Large targets; the choice does not depend on colour alone. |
| Signal meter | Bar history of the last two seconds | Shows the rhythm of dots and dashes, not just the current level. |
| Icons | Own line icons: flash (Send), waves (Receive), clock (History), sliders (Settings) | They show what the tabs do: light out, signal in, the past. Nothing suggests internet messaging. |
| Launcher icon | A lamp radiating three dots, three dashes and three dots | Says light, signal and SOS. |

## Principles used

| Source | Principle |
|---|---|
| One UI | **Viewing area above, interaction area below.** Tall screens are split: information at the top, controls in the lower part where a thumb reaches. |
| One UI | **Rounded cards** that group related content on a plain background. |
| One UI | **Bottom tabs** for the app's top-level sections, with clear icons and labels. |
| Android | **Follow the system** where it helps: themed icons, back gesture, language, font size. |
| Night and day | A dark, high-contrast look for the night and a light one for daylight; one accent colour; one alarm colour. |
| Android accessibility | Touch targets of at least 48 dp; meaning never carried by colour alone; screen-reader labels and announcements. |
| Android | Destructive actions are confirmed or can be undone. |
| Android | Layouts adapt to wide windows (unfolded Fold, tablet, landscape) and to the keyboard. |

## How the interface meets the principles

What the interface does today. Changing one of these reopens a problem that was found and solved in an earlier review.

| Area | What the interface does | Where |
|---|---|---|
| Main action | Each screen's main action is fixed at the bottom, full width and 56 dp high; it does not scroll with the content and ends at the keyboard when that is open | [`ActionScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| SOS | A red button at the top of Send sends SOS with one tap and repeats it until stopped | [04 Composing and sending](../features/04-compose-and-send.md) |
| Fits one screen | A compact page title; the whole Send screen, down to the choice of channels, fits on 360 × 780 dp without scrolling | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| Result first | On Receive the decoded message is the first card; controls come below it | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| Grouping | Related content sits in outlined cards; choices are tiles with an icon | [`SectionCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`ChoiceTile`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| Morse | Drawn as solid dots and bars; screen readers get the written code | [`MorseMarks`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/MorseMarks.kt) |
| Quick messages | Chips wrap onto several lines; in edit mode a tap on the whole chip removes it | [`QuickMessages`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| Undo | Deleting a history entry or clearing the history can be taken back from a bar at the bottom; clearing asks first | [`HistoryViewModel.undo`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryViewModel.kt) |
| Feedback | Character counter; progress bar and "Stop sending" while sending; a hint when no channel is chosen; a short tick on SOS, Send message, Stop, Listen and Undo | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt), [`Haptics`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Haptics.kt) |
| Signal meter | The level of the last two seconds as bars, with the on/off threshold as a line | [16 Signal meter](../features/16-calibration-signal-meter.md) |
| Plain words | Receive says that the tone is found automatically and names a frequency only while listening | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| Permissions | Asked at the moment they are needed; after a refusal the text names the permission and a button opens the app's settings | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt), [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| Not colour alone | Chosen channels and the chosen source carry a tick; the signal state has a text as well as a colour | [`ChoiceTile`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| Screen readers | Sliders say their name and value, received text is announced as it arrives, each delete button names its message | [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt), [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt), [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| Empty state | An empty history shows a centred icon and explanation | [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| Colours and mode | Own palette in light and dark, following the phone's mode; the window behind the app has the app's background colour, so starting it never flashes | [`Theme.kt`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt), [`themes.xml`](../../app/src/main/res/values/themes.xml) |
| Icons | Own tab and control icons; launcher icon with a monochrome layer for themed icons | [`SosinIcons`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinIcons.kt), [`ic_launcher.xml`](../../app/src/main/res/mipmap-anydpi/ic_launcher.xml) |
| Navigation | Bottom tabs for the three sections; Settings behind a button in the top bar with a back arrow; predictive back | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt), [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |
| Window sizes | Content is at most 640 dp wide and centred; on a phone on its side the tabs stand at the side; from 840 dp the history is shown beside Send | [`WindowLayout`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/WindowLayout.kt), [`MAX_CONTENT_WIDTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| Screen on | The screen stays on while listening | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| Languages | All texts are resources, in English and Estonian; the language can be chosen per app in the system settings | [17 Languages](../features/17-languages.md) |

Estonian:

![The four screens in Estonian](screens-estonian.png)

## Open items

Numbers are stable and never reused; O-01 and O-03 to O-07 were resolved and removed.

| # | Item | Why it is open | Recommendation |
|---|---|---|---|
| O-02 | Not verified on a phone or with TalkBack; this includes the touch feedback, both colour modes in sunlight and at night, and the side tabs | Needs a device, which the development environment does not have | Walk through each screen on a phone with default and largest font size, and with TalkBack |
| O-08 | No flex-mode (half-folded) layout | Not asked for; needs a device to judge | Put the result or message in the upper half and the controls in the lower half when the hinge is half open |
| O-09 | On a wide window the History tab repeats what is already beside Send | Kept so that the tabs are the same on every window size | Accept |

## Keeping the interface consistent

- Build screens from [`ActionScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`SectionCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt),
  [`PrimaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`StopButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`SecondaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt)
  and [`ChoiceTile`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt): results in cards at the
  top, one main action at the bottom.
- Take colours from `MaterialTheme.colorScheme` (defined in [`Theme.kt`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt)) and icons from
  [`SosinIcons`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinIcons.kt); amber means signal or main action, red means SOS and nothing else.
- Add a case to [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt) for a new
  screen or flow. Running `./gradlew :app:testDebugUnitTest` saves a picture of every screen to
  `app/build/outputs/roborazzi/`; look at them before merging.
- When an open item is resolved, remove it from the open items and describe what the interface now does under
  [How the interface meets the principles](#how-the-interface-meets-the-principles). A new item gets the next free `O-nn` number.
