# FunKick

[![Android CI](https://github.com/Pathrinarayanan/funkick/actions/workflows/android.yml/badge.svg)](https://github.com/Pathrinarayanan/funkick/actions/workflows/android.yml)

**Find people. Make plans. Go places.**

A group-first weekend companion app for Android, designed for Chennai. Discover small group plans, join or host them, chat with the crew, check in on the day and rate each other afterwards.

This is an MVP running on **mock data**: there is no backend, and no real people, payments or messages.

<p align="center">
<img src="docs/preview.gif" width="300" alt="Joining a plan: the ticket is stamped and you drop into the crew"><br>
<a href="https://github.com/Pathrinarayanan/funkick/releases/download/v1.0.0/funkick-demo.mp4">Watch the full demo (33 s)</a> · <a href="https://github.com/Pathrinarayanan/funkick/releases/latest">Download the APK</a>
</p>

<table>
<tr>
<td align="center" width="33%"><img src="docs/screenshots/discover.png" width="240" alt="This weekend"><br><sub><b>This weekend</b></sub></td>
<td align="center" width="33%"><img src="docs/screenshots/plan-details.png" width="240" alt="Your crew pass"><br><sub><b>Your crew pass</b></sub></td>
<td align="center" width="33%"><img src="docs/screenshots/join-moment.png" width="240" alt="You're in"><br><sub><b>You're in</b></sub></td>
</tr>
<tr>
<td align="center" width="33%"><img src="docs/screenshots/crew-chat.png" width="240" alt="Crew chat"><br><sub><b>Crew chat</b></sub></td>
<td align="center" width="33%"><img src="docs/screenshots/kick-off.png" width="240" alt="Kick off a plan"><br><sub><b>Kick off a plan</b></sub></td>
<td></td>
</tr>
</table>

## What's inside

- Onboarding, phone/OTP sign-in (demo code `123456`), profile setup with an 18+ check and a community pledge
- Full-bleed weekend posters with auto-advance, parallax and ambient colour
- Every plan is a ticket: joining stamps it, tears the stub and drops you into the crew
- Discover feed, filters, search, illustrated map, shared-element transitions
- Open joining, host approval, waitlist with auto-promotion, leave with undo
- Five-step create and edit flow with saved drafts
- Host tools: approve or decline, remove, close joining, cancel
- Group chat with replies, reactions and simulated crew members
- Check-in, SOS, ratings and a show-up score
- Report, block, safety centre, notifications, dark (default) and light themes

**Product rules:** plans are for three or more people, chat exists only inside a plan, meeting points are public, and there is no swiping or private messaging.

## Tech

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt, Coroutines/Flow, DataStore, Coil. The logo, map and fallback cover art are drawn in code.

## Architecture

```mermaid
flowchart LR
    UI["feature/*<br/>Compose screens"] --> VM["ViewModels<br/>StateFlow"]
    VM --> Repo["FunKickRepository<br/>(interface)"]
    Repo -. Hilt binding .-> Mock["Mock repository<br/>seed data + simulated crew"]
    Mock --> Rules["core/domain<br/>PlanRules · Discovery<br/>pure Kotlin"]
    VM --> Store["SettingsStore (DataStore)<br/>session · profile · settings"]
```

| Layer | Where | What it owns |
|---|---|---|
| UI | `feature/*`, `core/ui`, `core/designsystem` | Screens, shared components, theme and motion. No business logic. |
| State | `*ViewModel` | Turns repository flows into screen state, handles user intents |
| Data | `core/data` | `FunKickRepository` interface, the in-memory mock, DataStore settings, Hilt `DataModule` |
| Domain | `core/domain` | Plan rules as pure functions over immutable `AppData`: join, request, waitlist promotion, check-in window, reliability score, age gate, discovery filters and search |

**Key decisions**
- **Rules are pure functions** (`PlanRules.join(data, planId, now)` returns new `AppData`). They're deterministic, take time as a parameter, and are covered by JVM unit tests with no Android or mocking framework.
- **The repository is an interface.** Swapping the mock for a real backend is one Hilt binding. The UI and rules don't change.
- **Product rules are enforced in code, not just the UI:** at least 3 people per plan, chat only inside a plan, the host can't leave their own plan, and a full plan auto-promotes the waitlist.

**Next, if this became a real product:** a Ktor/Firebase backend behind `FunKickRepository`, WebSockets for crew chat, real location check-in, and push notifications.

## Run it

1. Open in Android Studio (JDK 21, compile SDK 36, Android 8.0+ device). It builds as-is, using Inter for headings.
2. Optional, for the intended display font: download **Satoshi** from [Fontshare](https://www.fontshare.com/fonts/satoshi) and copy `Satoshi-Medium.otf`, `Satoshi-Bold.otf` and `Satoshi-Black.otf` into `app/src/main/res/font/`, renamed to `satoshi_medium.otf`, `satoshi_bold.otf` and `satoshi_black.otf`. The build picks it up automatically.
3. `./gradlew :app:assembleDebug :app:testDebugUnitTest`

**Demo tips:** tap the version number in Settings seven times for the developer menu (slow or failing network, reset data). Plans and chats live in memory and reset when the app process restarts; sign-in, profile and settings are saved.

## Not in the MVP

Real backend and authentication, identity verification (badges are sample data), Google Maps, live WebSockets, push notifications, real location check-in and payments.

Venue and category photos come from Wikimedia Commons; authors and licences are listed in [docs/PHOTO_CREDITS.md](docs/PHOTO_CREDITS.md) and in Settings → Photo credits. They illustrate the sample plans and may not show the exact venue.

Inter is used under the SIL Open Font License. Satoshi is used under the Fontshare Free Font License.

## License

[MIT](LICENSE) © Pathri Narayanan
