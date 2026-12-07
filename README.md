# Bingo Bigul (Android)

An American 75-ball Bingo game for Android built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, and **Room**.

## Features

- **Player Authentication & Registration**: Sign in or register new accounts (starting with 50 bonus coins) with salted PBKDF2 password hashing stored locally in Room.
- **Card Marketplace Lobby**: Browse and purchase 1 to 8 Bingo cards per round (2 coins per card) with animated balance tracking.
- **Live 75-Ball Bingo Gameplay**:
  - 3-second pre-game countdown timer.
  - Animated 75-ball glass blower globe and 5-ball drawn tube (`B` 1–15, `I` 16–30, `N` 31–45, `G` 46–60, `O` 61–75).
  - Interactive 5×5 cards with center `FREE` spot, manual marking, confirmed daubs, and animated win-pattern previews (Horizontal, Vertical, Diagonal, Four Corners).
  - Round summary dialog awarding 50 coins per Bingo won.
- **Back Office Player Management**: Admin portal (`testadmin@bingobigul.com` / `Bingo!@#`) with search, column sorting (Email, Name, Balance, Wins), and full player CRUD (Create, View Info, Edit, Delete).

## Demo Credentials

- **Demo Player**: `player@bingobigul.com` / `Bingo123!`
- **Back Office Admin**: `testadmin@bingobigul.com` / `Bingo!@#`

## Build & Test

- Compile debug APK: `gradle assembleDebug`
- Run unit tests: `gradle :app:testDebugUnitTest`
