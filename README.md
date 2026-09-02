# BradGuard

Two Android apps that talk to each other **only** over your private Tailscale
network — no cloud relay, no subscriptions, no external server.

> This repo also contains **Crockpot Planner**, an unrelated standalone
> meal-planning app in `mealplanner/` - see [`mealplanner/README.md`](mealplanner/README.md).
> It shares this Gradle project for convenience only.

- **BradGuard Child** — sideloaded on the monitored device. Captures SMS,
  watches other apps' notifications for flagged content, runs a local kill
  switch, and pushes alerts/summaries to the parent devices.
- **BradGuard** (parent) — installed on each parent's phone. Shows a
  dashboard, receives push alerts, and can pull summaries/texts or kill the
  child device's internet, all over Tailscale.

## Repo layout

```
BradGuard/
├── common/   shared Kotlin - the HTTP wire-protocol DTOs and route constants
├── child/    BradGuard Child (applicationId com.bradguard.child)
└── parent/   BradGuard (applicationId com.bradguard.parent)
```

See inline KDoc on `AppGraph`, `ChildHttpServer`, and `ParentHttpServer` in
each module for how the pieces wire together.

## How the two apps talk to each other

Both apps run a small embedded HTTP server (NanoHTTPD) bound to whatever
Tailscale network interface the device has, and both require every request
to carry a shared **pairing token** (`X-BradGuard-Token` header). There is no
other auth - it relies entirely on Tailscale keeping the network private.

**Child device serves** (parent polls/commands these):

| Route | Method | Purpose |
|---|---|---|
| `/api/status` | GET | device label, kill-switch state, last message time |
| `/api/summary/today` | GET | today's message count, in/out split, contacts |
| `/api/messages/today` | GET | today's full message list (flagged marked) |
| `/api/alerts` | GET | last 30 days of keyword hits |
| `/api/kill` | POST | activates the VPN kill switch |
| `/api/restore` | POST | deactivates it |

**Parent device serves** (child pushes to these in real time):

| Route | Method | Purpose |
|---|---|---|
| `/api/alert` | POST | a single keyword hit, as soon as it happens |
| `/api/summary` | POST | the daily summary, at the configured time |

Default ports: child `8787`, parent `8788` (both configurable in-app).

## Building

This needs the Android SDK and Android Studio (or `sdkmanager` + the command
line tools) - it was **not** built/compiled in the environment this code was
generated in, which has no Android SDK and no network access to
`dl.google.com`. Before you ship it:

1. Open the repo root in Android Studio (Giraffe/Koala or newer) and let it
   sync - it will prompt to install any missing SDK platform/build-tools.
2. Build each app: `./gradlew :child:assembleDebug` and
   `./gradlew :parent:assembleDebug` (or use the Studio run configurations).
3. Read through the generated code once with the debugger/lint before
   installing it on a real device - treat this as a strong first draft, not
   a finished, field-tested product.
4. For a real release build you'll need your own signing keystore - none is
   checked in. `./gradlew :child:assembleRelease` /
   `:parent:assembleRelease` once you've configured `signingConfigs` in the
   respective `build.gradle.kts`.

Requires JDK 17, minSdk 26, compileSdk/targetSdk 34, Kotlin 1.9.24, AGP 8.5.2.

## Setup, start to finish

### 1. Tailscale

Make sure Tailscale is installed and signed in to the same tailnet on
Caleb's phone and on both parent phones (you said it already is). Note
Caleb's device's Tailscale IP or MagicDNS name (e.g. `100.x.y.z` or
`calebs-pixel`) from the Tailscale app - you'll need it for step 4.

### 2. Install BradGuard Child on Caleb's phone

1. In Google Family Link, temporarily toggle **"Apps from unknown sources"**
   on for Caleb's account/device.
2. Sideload `child-debug.apk` (via `adb install`, a cable, or a private
   file transfer - not email/cloud storage, since the whole point is no
   cloud dependency).
3. Toggle **"Apps from unknown sources"** back off in Family Link.
4. Open BradGuard Child and walk through its setup screen in order:
   - Grant SMS/contacts permission.
   - Tap through to Android's notification-listener settings and enable
     BradGuard Child there (Android doesn't allow a runtime-permission
     popup for this, only a settings toggle).
   - Exempt the app from battery optimization (important - without this,
     aggressive OEM task killers will eventually stop the service anyway;
     see Limitations below).
   - Grant the VPN consent prompt (needed for the kill switch; it's a one-time
     system dialog, not a real VPN connection - see "Kill switch" below).
   - Copy the **pairing token** shown on screen - you'll enter this in both
     parent apps.
   - Optionally review/edit the keyword watch-list.
   - Tap **Start monitoring**.

### 3. Install BradGuard on your phone and your wife's phone

Sideload `parent-debug.apk` the same way (no Family Link toggle needed on
your own phones). On first launch, each parent app asks for:

- A label for the child device (e.g. "Caleb's phone").
- Caleb's Tailscale IP/hostname and port (`8787` by default).
- The pairing token you copied in step 2.

Then **Save & start listening**.

### 4. Point the child app at both parent phones

Back in BradGuard Child, open **Parent devices** and add one entry per
parent phone: a label, that phone's Tailscale IP/hostname, and its port
(`8788` by default). This is how the child app knows where to push
real-time alerts and the daily summary - it never receives inbound
connections other than from those you've paired, and never phones home
anywhere else.

## Kill switch, honestly

`BlackHoleVpnService` establishes a local VPN interface that captures every
route and never reads from it - packets go nowhere, nothing leaves the
device, but nothing is *sent* anywhere either (there is no VPN server). This
is a real, standard Android technique, but two things to know:

- Android always shows a persistent key/VPN icon in the status bar while any
  VPN is active on the device - this can't be hidden, it's OS-level.
- The very first activation requires the one-time system VPN consent dialog,
  which BradGuard Child gets out of the way during setup so the "Kill
  Internet" button from the parent app never has to prompt Caleb later.

## Limitations / next steps

- **OEM battery management.** Some manufacturers (Samsung, Xiaomi, OnePlus,
  etc.) aggressively kill background services regardless of the standard
  Android battery-optimization exemption. The keep-alive `WorkManager` job
  and boot receiver mitigate this but can't fully defeat it - check the
  specific device's battery settings for an app-specific "no restrictions"
  option.
- **No screen mirroring**, by design - Android requires a visible,
  non-suppressible user consent prompt (`MediaProjection`) every time it's
  used, which defeats the purpose and isn't something this app works around.
- **Single child device.** The parent app currently pairs with one child
  device; extending `SettingsStore`/`ChildApiClient` to a list of devices
  (mirroring `ParentEndpointEntity` on the child side) is a natural next
  step if you add more kids' phones later.
- **Keyword matching is intentionally simple** (word-boundary/substring, no
  NLP) so it's fully explainable and editable in-app - expect to tune the
  watch-list after seeing real false positives/negatives.
- **Alert delivery has one retry path**: if no parent device is reachable
  when an alert fires, it's retried by the 15-minute keep-alive job. Daily
  summaries are fire-and-forget (no retry) - if a parent phone is offline at
  the scheduled time, that day's summary push is simply missed on that
  phone (still visible next time you open **Text Summary**, which always
  pulls live).
