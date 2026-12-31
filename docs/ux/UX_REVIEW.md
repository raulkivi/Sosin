# UX and UI review

Review of the Sosin user interface against Android best practice and Samsung's One UI layout principles,
the "Signal" design that followed from it, the improvements made, and what is still open.

**How it was checked:** by reading every screen's code and by rendering the real interface on the JVM
at the size of a Galaxy S24 (360 × 780 dp), upright and on its side
([`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt)). It has **not**
been tried on a physical phone, so font rendering, the keyboard, animations and TalkBack behaviour are unverified.

## Result

Send, Receive, History and Settings:

![Send, Receive, History and Settings](screens.png)

Sending SOS, editing quick messages, a message with a position, and undo after a delete:

![States](screens-states.png)

## The "Signal" design

Chosen from three proposals (Signal, Conversation, System refined) after a review of the design and icons.

| Part | Decision | Why |
|---|---|---|
| Colours | Always dark: background `#0B0F14`, cards `#161D27`, text `#F2F5F8`, amber `#FFB020` for signals and main actions, red `#FF5A3C` for SOS only | The app is used mostly at night, where a bright screen blinds. Red is kept for one thing so that it is found at once. The phone's wallpaper colours are no longer used. |
| Contrast | Text on background 17.6:1, muted text 7.9:1 (6.9:1 on cards), amber 10.5:1, text on amber 10.1:1, text on SOS red 6.3:1 | All above the 4.5:1 that WCAG AA asks for. |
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
| Night use | One dark, high-contrast look; one accent colour; one alarm colour. |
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

Estonian:

![The four screens in Estonian](screens-estonian.png)

## Already in line

- Bottom tab bar with three top-level sections; Settings behind a button in the top bar, with a back arrow.
- The screen stays on while listening; clearing the history asks first.
- Permissions are requested at the moment they are needed.

## Still open

| # | Item | Why it is open | Recommendation |
|---|---|---|---|
| O-02 | Not verified on a Galaxy phone or with TalkBack | No device available | Walk through each screen on an S24 with default and largest font size, and with TalkBack |
| O-03 | No light look | The app is always dark by design | Accept; add a light scheme to `Theme.kt` only if daytime readability in sunlight proves a problem on a device |
| O-04 | No haptic feedback on actions | Minor | Add a light haptic on Send, Listen and Undo |
| O-05 | Fold: no two-pane layout or flex-mode support | Content is only centred on wide screens | Show Send and History side by side on wide windows |
| O-07 | The Receive screen still explains the tone search in technical terms ("400–20000 Hz") | Not part of the redesign | Shorten to plain words and move the numbers to Settings |
| O-06 | The sideways phone layout leaves little room for content | Bottom tabs and the action bar take most of the height | Use a navigation rail on the side when the window is low and wide |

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
