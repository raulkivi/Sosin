# UX and UI review

Review of the Sosin user interface against Android best practice and Samsung's One UI layout principles,
the "Signal" design that followed from it, the improvements made, and what is still open.

**How it was checked:** by reading every screen's code and by rendering the real interface on the JVM
at the size of a Galaxy S24 (360 × 780 dp), in light and dark mode, upright and on its side, and at 900 × 800 dp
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

Chosen from three proposals (Signal, Conversation, System refined) after a review of the design and icons.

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
| Icons | Own line icons: flash (Send), waves (Receive), clock (History), sliders (Settings) | The paper plane and the download arrow suggested internet messaging and file download. |
| Launcher icon | A lamp radiating three dots, three dashes and three dots | Says light, signal and SOS; the old icon read as a typing indicator. |

## Principles used

| Source | Principle |
|---|---|
| One UI | **Viewing area above, interaction area below.** Tall screens are split: information at the top, controls in the lower part where a thumb reaches. |
| One UI | **Rounded cards** that group related content on a near-black background. |
| One UI | **Bottom tabs** for the app's top-level sections, with clear icons and labels. |
| Android | **Follow the system** where it helps: themed icons, back gesture, language, font size. |
| Night and day | A dark, high-contrast look for the night and a light one for daylight; one accent colour; one alarm colour. |
| Android accessibility | Touch targets of at least 48 dp; meaning never carried by colour alone; screen-reader labels and announcements. |
| Android | Destructive actions are confirmed or can be undone. |
| Android | Layouts adapt to wide windows (unfolded Fold, tablet, landscape) and to the keyboard. |

## Findings and what was done

| # | Finding (before) | Severity | Improvement | Where |
|---|---|---|---|---|
| U-01 | Main buttons (Send, Listen) sat in the middle of a scrolling page and moved with the content | High | Main action fixed at the bottom of every screen, full width, 56 dp high | [`ActionScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`PrimaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-02 | On Receive, the decoded message was at the very bottom, below controls and help text | High | Result card comes first; controls moved below it and the buttons to the bottom | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| U-03 | Removing a quick message meant hitting an 18 dp cross inside a chip | High | Edit mode: a tap on the whole chip removes it | [`QuickMessages`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-04 | Deleting a history entry was immediate and final | High | Undo bar after deleting one entry or clearing all | [`HistoryViewModel.undo`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryViewModel.kt), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-05 | Small fixed title "Sosin · Morse"; no page title | Medium | Compact title naming the page; a large collapsing title was tried and dropped because it pushed the channel choice off the screen (U-19) | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-06 | Flat page of loose controls and labels | Medium | Content grouped into outlined cards | [`SectionCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-07 | Tabs used text glyphs ("·–", "≡") as icons | Medium | Icons with labels; now the app's own: flash, waves, clock (U-23) | [`Tab`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-08 | Quick messages in a sideways-scrolling row hid most of them | Medium | Chips wrap onto several lines | [`QuickMessages`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-09 | After refusing a permission the user was told to find the system settings themselves | Medium | "Open app settings" button; the text names the permission | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| U-10 | The keyboard could cover the Send button | Medium | Content and actions end at the keyboard | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-11 | App window was white for a moment when starting in dark mode | Medium | Window as dark as the app in both modes | [`values/themes.xml`](../../app/src/main/res/values/themes.xml) |
| U-12 | Content stretched over the full width of wide screens | Medium | Content limited to 640 dp and centred | [`MAX_CONTENT_WIDTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-13 | Chosen send channels shown by colour only | Low | Tick on each chosen channel tile | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-14 | No feedback on message length until the limit was hit; no progress while sending | Low | Character counter; progress bar and "Stop sending" while sending; hint when no channel is chosen | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-15 | Screen readers: sliders read as percentages, received text not announced, delete buttons all called "Delete" | Low | Sliders say name and value, received text is a live region, delete buttons name their message, card titles are headings | [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt), [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt), [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| U-16 | Empty history was one line of text in a corner | Low | Centred empty state with icon | [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| U-17 | No themed (monochrome) launcher icon; no predictive back animation | Low | Monochrome icon layer; predictive back enabled | [`ic_launcher.xml`](../../app/src/main/res/mipmap-anydpi/ic_launcher.xml), [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |

| U-18 | All texts were hard-coded in English | Medium | Texts moved to resources; Estonian translation; language selectable per app in the system settings | [17 Languages](../features/17-languages.md) |
| U-19 | The large title left the top fifth of Send empty, so the channel choice was cut off behind the Send button | High | Compact title; counter moved beside the location button; everything fits on 360 × 780 dp | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt), [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-20 | SOS, the app's purpose, was one of four equal chips and needed two taps | High | Red SOS button on top of Send: one tap, repeats until stopped | [04 Composing and sending](../features/04-compose-and-send.md) |
| U-21 | Morse preview in thin, small typed characters | Medium | Solid dots and bars | [`MorseMarks`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/MorseMarks.kt) |
| U-22 | Colours came only from the phone's wallpaper; no look of its own | Medium | The "Signal" colours and title font | [`Theme.kt`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt) |
| U-23 | Tab icons suggested internet messaging (paper plane) and file download (arrow); launcher icon read as a typing indicator | Medium | Own icons and a new launcher icon | [`SosinIcons`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinIcons.kt), [`ic_launcher_foreground.xml`](../../app/src/main/res/drawable/ic_launcher_foreground.xml) |
| U-24 | The signal meter showed only the current level | Low | Bar history of the last two seconds | [16 Signal meter](../features/16-calibration-signal-meter.md) |
| U-25 | No light look: a dark screen is hard to read in sunlight (was O-03) | Medium | Light colour scheme that follows the phone's mode | [`Theme.kt`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt) |
| U-26 | No touch feedback on actions (was O-04) | Low | A short tick on SOS, Send message, Stop, Listen and Undo | [`Haptics`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Haptics.kt) |
| U-27 | Wide windows only centred the content (was O-05) | Medium | From 840 dp the history is shown beside Send | [`WindowLayout`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/WindowLayout.kt), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-28 | On a phone on its side the bottom tabs and the action bar left little room for content (was O-06) | Medium | Tabs at the side when the window is low and wide | [`WindowLayout`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/WindowLayout.kt) |
| U-29 | Receive explained the tone search in technical terms, "400–20000 Hz" (was O-07) | Low | One plain sentence; the frequency is named only once a tone is being listened to | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |

Estonian:

![The four screens in Estonian](screens-estonian.png)

## Already in line

- Bottom tab bar with three top-level sections; Settings behind a button in the top bar, with a back arrow.
- The screen stays on while listening; clearing the history asks first.
- Permissions are requested at the moment they are needed.

## Still open

| # | Item | Why it is open | Recommendation |
|---|---|---|---|
| O-02 | Not verified on a phone or with TalkBack; this includes the touch feedback, both colour modes in sunlight and at night, and the side tabs | Needs a device, which the development environment does not have | Walk through each screen on an S24 with default and largest font size, and with TalkBack |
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
