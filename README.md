# E-Rickshaw Battery Pro

Smart Android app (Kotlin + Jetpack Compose) designed for Indian E-Rickshaw drivers to **optimize battery life, extend daily range, stop overcharging, and track daily profit vs electricity cost** — no extra hardware needed.

## Features

- **Lead-Acid (4×12V 48V) & Lithium LiFePO4 (16S 51.2V) Support:** Accurate resting-voltage ↔ SOC% curves tailored for both chemistries.
- **Smart Range Estimator:** Accounts for Battery SOH%, passenger load (`Solo` → `Full + Luggage`), road type (`Flat` / `Traffic` / `Slope`), and target speed (`18–22 km/h` eco sweet spot).
- **Live GPS Eco Speedometer:** Uses phone GPS to show color-coded real-time speed (`Green`: 15–22 km/h eco zone, `Amber`: 22–26 km/h, `Red`: >26 km/h heavy drain).
- **Anti-Overcharge Charging Timer & Alarm:** Calculates charging time, wall units (`kWh`), and bill (`₹`) for `80% Eco`, `85% Daily`, or `100% Full`, and triggers a foreground **sound + vibration alarm** when done.
- **Daily Profit & Savings Log:** Tracks `km`, `units (kWh)`, electricity cost (`₹/km`), `Wh/km` efficiency, estimated petrol savings, and net profit.
- **Battery Health & Maintenance Reminders:** Distilled water checks, gravity checks, monthly 100% LiFePO4 balance charge, terminal cleaning, and tyre pressure reminders.
- **Bilingual UI (Hinglish / English):** One-tap `HI / EN` toggle right in the top bar.

## Download APK

- **Direct APK:** Download `ERickshaw-Battery-Pro-debug.apk` from the latest [GitHub Release](../../releases).
- **Or from Actions:** Open the **Actions** tab → latest green **Build Android APK** run → download **ERickshaw-Battery-Pro-APK**.
