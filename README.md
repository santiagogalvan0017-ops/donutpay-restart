# Donut Pay Alerts (Fabric, Minecraft Java 1.21.11)

Client-side mod that watches for DonutSMP "paid you" messages and shows a tiered
visual + sound when you get paid. It only changes what YOU see and hear.

| Amount            | Result                                                   |
|-------------------|----------------------------------------------------------|
| $1 – $999K        | Nothing (still saved to your log)                        |
| $1M – $9.99M      | Small green banner, quick "cha-ching"                    |
| $10M – $99.99M    | Cyan banner with glow + sparkles, chime sounds           |
| $100M – $999.99M  | Big gold banner, flash, lots of sparkles, fanfare        |
| $1B+              | Full-screen rainbow celebration, confetti, big sound show|

## Commands
- `/donutpay test 1.5m` – preview a tier (try `1m`, `20m`, `300m`, `1b`)
- `/donutpay total` – total you've received
- Payment history is saved to `.minecraft/config/donutpay-payments.csv`

## IMPORTANT: the .zip is NOT the mod
The `.zip` you download is the *source code*. Fabric only loads a compiled **.jar** file.
You must build the jar first (below), then put that single `.jar` in `.minecraft/mods`.
You also need **Fabric Loader 0.18.1+** and **Fabric API for 1.21.11** (as a jar in the same `mods` folder).

## Build the jar - Option A: no installs (GitHub)
1. Make a free GitHub account, create a new repository, and upload all the files from this folder
   (including the hidden `.github` folder).
2. Open the **Actions** tab -> the "Build mod jar" run -> when it turns green, download the
   **donutpay-jar** artifact at the bottom. Unzip it: inside is `donutpay-1.0.0.jar`.

## Build the jar - Option B: on your PC
1. Install **JDK 21** (Adoptium Temurin 21) and **IntelliJ IDEA Community**.
2. *File -> Open* this folder. If asked, choose "Trust project". Wait for Gradle to finish syncing.
   (In *Settings -> Build Tools -> Gradle*, set "Use Gradle from" to the `gradle-wrapper.properties` file.)
3. Open the Gradle panel -> *Tasks -> build -> build*. The jar appears at `build/libs/donutpay-1.0.0.jar`.
4. To test inside a dev game instead: *Tasks -> fabric -> runClient*.

Terminal alternative: install Gradle 9.2+, then run `gradle build`.

**If Gradle sync complains about the wrapper:** go to https://fabricmc.net/develop, pick Minecraft 1.21.11,
generate a blank template, then copy this project's `src` folder over the template's `src`.

## If payments aren't detected
DonutSMP's exact wording might differ from what I assumed. Open `PaymentParser.java` and
edit the `PAID_YOU` pattern to match the real message. Tip: pay yourself a small amount from
an alt and look at the chat line.

## Customizing
- Thresholds, colors, durations: `Tier.java`
- Sounds: `PaymentSounds.java` (swap in any `SoundEvents.*` and pitch)
- Visuals: `PaymentOverlay.java`

## Using your own sound files (optional)
1. Put `.ogg` files in `src/main/resources/assets/donutpay/sounds/`.
2. Create `src/main/resources/assets/donutpay/sounds.json`:
   `{ "big_pay": { "sounds": ["donutpay:big_pay"] } }`
3. In code: `SoundEvent BIG_PAY = SoundEvent.of(Identifier.of("donutpay", "big_pay"));`
   and use it in `PaymentSounds` instead of a vanilla sound.

## Other Minecraft versions
Get matching values from https://fabricmc.net/develop and update `gradle.properties`
and `fabric.mod.json`. Code is written for 1.21.11 (Yarn names); older/newer versions need small edits.
