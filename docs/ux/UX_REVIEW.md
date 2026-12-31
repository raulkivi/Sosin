# UX and UI review

Review of the Sosin user interface against Samsung's One UI design principles and general Android
best practice, the improvements made, and what is still open.

**How it was checked:** by reading every screen's code and by rendering the real interface on the JVM
at the size of a Galaxy S24 (360 × 780 dp), in light and dark mode and on its side
([`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt)). It has **not**
been tried on a physical Galaxy phone, so font rendering, One UI system colours, the keyboard, animations
and TalkBack behaviour are unverified.

## Result

Send, Receive, History and Settings in light mode:

![Send, Receive, History and Settings](screens-light.png)

Sending, editing quick messages, undo after a delete, and dark mode:

![States and dark mode](screens-states-dark.png)

## Principles used

| Source | Principle |
|---|---|
| One UI | **Viewing area above, interaction area below.** Tall screens are split: information at the top, controls in the lower part where a thumb reaches. |
| One UI | **Large title** that takes the top of the page and shrinks when the content is scrolled. |
| One UI | **Rounded cards** that group related content on a tinted background; near-black background in dark mode. |
| One UI | **Bottom tabs** for the app's top-level sections, with clear icons and labels. |
| One UI / Android | **Follow the system:** wallpaper colours, light/dark mode, themed icons, back gesture. |
| Android accessibility | Touch targets of at least 48 dp; meaning never carried by colour alone; screen-reader labels and announcements. |
| Android | Destructive actions are confirmed or can be undone. |
| Android | Layouts adapt to wide windows (unfolded Fold, tablet, landscape) and to the keyboard. |

## Findings and what was done

| # | Finding (before) | Severity | Improvement | Where |
|---|---|---|---|---|
| U-01 | Main buttons (Send, Listen) sat in the middle of a scrolling page and moved with the content | High | Main action fixed at the bottom of every screen, full width, 52 dp high | [`ActionScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`PrimaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-02 | On Receive, the decoded message was at the very bottom, below controls and help text | High | Result card comes first; controls moved below it and the buttons to the bottom | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| U-03 | Removing a quick message meant hitting an 18 dp cross inside a chip | High | Edit mode: a tap on the whole chip removes it | [`QuickMessageCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-04 | Deleting a history entry was immediate and final | High | Undo bar after deleting one entry or clearing all | [`HistoryViewModel.undo`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryViewModel.kt), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-05 | Small fixed title "Sosin · Morse"; no page title | Medium | Large collapsing title naming the page (small bar when the phone is on its side) | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-06 | Flat page of loose controls and labels | Medium | Content grouped into rounded cards on a tinted background, in light and dark mode | [`SectionCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-07 | Tabs used text glyphs ("·–", "≡") as icons | Medium | Real icons with labels | [`Tab`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-08 | Quick messages in a sideways-scrolling row hid most of them | Medium | Chips wrap onto several lines | [`QuickMessageCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-09 | After refusing a permission the user was told to find the system settings themselves | Medium | "Open app settings" button; the text names the permission | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt) |
| U-10 | The keyboard could cover the Send button | Medium | Content and actions end at the keyboard | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt) |
| U-11 | App window was white for a moment when starting in dark mode | Medium | Dark window theme | [`values-night/themes.xml`](../../app/src/main/res/values-night/themes.xml) |
| U-12 | Content stretched over the full width of wide screens | Medium | Content limited to 640 dp and centred | [`MAX_CONTENT_WIDTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) |
| U-13 | Chosen send channels shown by colour only | Low | Tick on each chosen channel | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-14 | No feedback on message length until the limit was hit; no progress while sending | Low | Character counter; progress bar and "Stop sending" while sending; hint when no channel is chosen | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |
| U-15 | Screen readers: sliders read as percentages, received text not announced, delete buttons all called "Delete" | Low | Sliders say name and value, received text is a live region, delete buttons name their message, card titles are headings | [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt), [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt), [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| U-16 | Empty history was one line of text in a corner | Low | Centred empty state with icon | [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt) |
| U-17 | No themed (monochrome) launcher icon; no predictive back animation | Low | Monochrome icon layer; predictive back enabled | [`ic_launcher.xml`](../../app/src/main/res/mipmap-anydpi/ic_launcher.xml), [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |

| U-18 | All texts were hard-coded in English | Medium | Texts moved to resources; Estonian translation; language selectable per app in the system settings | [17 Languages](../features/17-languages.md) |

Estonian:

![The four screens in Estonian](screens-estonian.png)

## Already in line

- Colours follow the phone's palette and light/dark mode.
- Bottom tab bar with three top-level sections; Settings behind a gear icon with a back arrow.
- The screen stays on while listening; clearing the history asks first.
- Permissions are requested at the moment they are needed.

## Still open

| # | Item | Why it is open | Recommendation |
|---|---|---|---|
| O-02 | Not verified on a Galaxy phone or with TalkBack | No device available | Walk through each screen on an S24 with default and largest font size, and with TalkBack |
| O-03 | Material components, not Samsung's own widgets | Samsung publishes no Compose library; the look is approximated with Material 3 | Accept, or restyle further (One UI fonts cannot be bundled) |
| O-04 | No haptic feedback on actions | Minor | Add a light haptic on Send, Listen and Undo |
| O-05 | Fold: no two-pane layout or flex-mode support | Content is only centred on wide screens | Show Send and History side by side on wide windows |
| O-06 | The sideways phone layout leaves little room for content | Bottom tabs and the action bar take most of the height | Use a navigation rail on the side when the window is low and wide |

## Keeping the interface consistent

- Build screens from [`ActionScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt), [`SectionCard`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt),
  [`PrimaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt) and [`SecondaryButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt): results in cards at the
  top, one main action at the bottom.
- Add a case to [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt) for a new
  screen or flow. Running `./gradlew :app:testDebugUnitTest` saves a picture of every screen to
  `app/build/outputs/roborazzi/`; look at them before merging.
