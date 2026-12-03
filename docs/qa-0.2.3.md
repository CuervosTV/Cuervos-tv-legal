# CUERVOS TV - 0.2.3 validation

## Automated
- Build and sign the test APK; verify package and signature.
- Host Java check of bounded bitrate adaptation: debounce, minimum, recovery, maximum, reset, no change for low bitrate without congestion.

## Device acceptance (not executed by CI)
- Install as an update; preserve match, profiles, logos and settings.
- Confirm landscape preview, controls, all 12 scoreboards and animations.
- Record a 60-second local clip with a visible clap; play the exported file and check image/sound alignment at start and end. Verify mic-off behavior. Check a longer recording and available storage.
- In an authorized, restricted-audience Facebook test, check receiver picture/audio and graphics; never share stream keys or credentials. Compare visible clap with sound at start and after 15 minutes. Verify cancellation and reconnection using a short, controlled network interruption.
- Check instant replay at 5/10/15/30 seconds, including slow speed, cancellation, return to live, and subsequent buffer refill. No replay audio; no simultaneous MP4 recording for instant replay.
- Run a full-length test match. Record battery before/after, FPS, thermal status, available storage, disconnects, and any crashes. Stop on temperature warning. Compare economy mode enabled/disabled in comparable conditions.
- Verify privacy/data deletion documentation reflects local video, saved team data and cache. Obtain permissions for the event and participants; do not publish private material.

## Release gate
No public Play release until device tests, privacy review, current Play requirements, release signing and production build have been validated. The test package is not a release build.
