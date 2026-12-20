# FunKick

**Find people. Make plans. Go places.**

A group-first weekend companion app for Android, designed for Chennai. Discover small group plans, join or host them, chat with the crew, check in on the day and rate each other afterwards.

This is an MVP running on **mock data**: there is no backend, and no real people, payments or messages.

| This weekend | Your crew pass | You're in |
|---|---|---|
| ![Discover](docs/screenshots/discover.png) | ![Plan details](docs/screenshots/plan-details.png) | ![Join moment](docs/screenshots/join-moment.png) |

| Crew chat | Kick off |
|---|---|
| ![Chat](docs/screenshots/crew-chat.png) | ![Kick off](docs/screenshots/kick-off.png) |

Demo video: [docs/funkick-demo.mp4](docs/funkick-demo.mp4)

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

`core/domain` holds the business rules as pure Kotlin with unit tests. The UI talks to a `FunKickRepository` interface, so a real backend can replace the mock through one Hilt binding.

## Run it

1. Download **Satoshi** from [Fontshare](https://www.fontshare.com/fonts/satoshi) and copy `Satoshi-Medium.otf`, `Satoshi-Bold.otf` and `Satoshi-Black.otf` into `app/src/main/res/font/`, renamed to `satoshi_medium.otf`, `satoshi_bold.otf` and `satoshi_black.otf`.
2. Open in Android Studio (JDK 17+, compile SDK 36, Android 8.0+ device).
3. `./gradlew :app:assembleDebug :app:testDebugUnitTest`

**Demo tips:** tap the version number in Settings seven times for the developer menu (slow or failing network, reset data). Plans and chats live in memory and reset when the app process restarts; sign-in, profile and settings are saved.

## Not in the MVP

Real backend and authentication, identity verification (badges are sample data), Google Maps, live WebSockets, push notifications, real location check-in and payments.

Venue and category photos come from Wikimedia Commons; authors and licences are listed in [docs/PHOTO_CREDITS.md](docs/PHOTO_CREDITS.md) and in Settings → Photo credits. They illustrate the sample plans and may not show the exact venue.

Inter is used under the SIL Open Font License. Satoshi is used under the Fontshare Free Font License.
