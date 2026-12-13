# Trackr

[![CI](https://github.com/s3nafps/trackr/actions/workflows/ci.yml/badge.svg)](https://github.com/s3nafps/trackr/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/s3nafps/trackr?label=download)](https://github.com/s3nafps/trackr/releases/latest)

Trackr helps you keep track of movies, TV shows and anime on Android. Pick up where you left off,
find something to watch tonight or plan a movie night with friends. Your library works offline
and syncs across devices.

## Download

[Download the latest APK](https://github.com/s3nafps/trackr/releases/latest) for Android 8.0 or newer.
Open it on your phone and allow the install when Android asks. While Google sign-in is in testing,
only accounts added as test users can sign in.

## Screenshots

Switch between **Cinema** and **Signal** in Settings. Tap any thumbnail to open the full screenshot.

### Cinema

Pick up an episode on Home, browse your library by poster or open a movie to rate it and watch the trailer.

<p align="center">
  <a href="docs/screenshots/cinema-home.webp"><img src="docs/screenshots/thumbs/cinema-home.webp" width="32%" alt="Cinema Home with Arcane, episodes in progress and tonight’s pick"></a>
  <a href="docs/screenshots/cinema-library.webp"><img src="docs/screenshots/thumbs/cinema-library.webp" width="32%" alt="Cinema Library with nine shows in a poster grid"></a>
  <a href="docs/screenshots/cinema-detail.webp"><img src="docs/screenshots/thumbs/cinema-detail.webp" width="32%" alt="Dune Part Two with a personal rating, synopsis and trailer in Cinema"></a>
</p>

### Signal

See what’s on deck, check episode progress on each ticket and explore the picks in Discover.

<p align="center">
  <a href="docs/screenshots/signal-home.webp"><img src="docs/screenshots/thumbs/signal-home.webp" width="32%" alt="Signal Home with Chainsaw Man and two shows on deck"></a>
  <a href="docs/screenshots/signal-library.webp"><img src="docs/screenshots/thumbs/signal-library.webp" width="32%" alt="Signal Library with ticket-style rows and episode progress bars"></a>
  <a href="docs/screenshots/signal-discover.webp"><img src="docs/screenshots/thumbs/signal-discover.webp" width="32%" alt="Signal Discover with genre filters and Blade Runner 2049 featured"></a>
</p>

### Watching with friends

Trade recommendations, build a shared list for Movie Night and share your year in review.

<p align="center">
  <a href="docs/screenshots/cinema-friends.webp"><img src="docs/screenshots/thumbs/cinema-friends.webp" width="32%" alt="Friends feed with recommendations, ratings and reactions"></a>
  <a href="docs/screenshots/signal-shared.webp"><img src="docs/screenshots/thumbs/signal-shared.webp" width="32%" alt="Friday movie night watchlist with six films from three friends"></a>
  <a href="docs/screenshots/cinema-review.webp"><img src="docs/screenshots/thumbs/cinema-review.webp" width="32%" alt="Year in review with favorite titles and a monthly viewing chart"></a>
</p>

_Screenshots use sample accounts and artwork from [TMDB](https://www.themoviedb.org/).
This product uses the TMDB API but is not endorsed or certified by TMDB._

## Features
- **Discover & search**: continue watching, a "For You" row of recommendations based on what you rated highly,
  upcoming library releases, popular new English-language movies and TV shows, trending anime, and a general anime airing schedule. Search includes endless Discover and Trending feeds with type and genre
  filters; carousels, search results and trending keep loading as you scroll. Search covers TMDB + AniList with type and
  genre filters, debounce and recent searches. Adding a title asks for its status (and optionally rating and progress).
- **Title pages**: trailer, where to watch in your country (stream / free / rent / buy, via JustWatch), cast, seasons,
  related anime (prequels, sequels…), more like this, friends who watched, and a rating/progress sheet.
- **My List**: Watching / Completed / Plan to Watch / Dropped tabs, grid or list, sort and filter, +1 episode;
  offline-first with last-write-wins sync; new-episode alerts.
- **Import & export**: AniList (username), MyAnimeList (export file), Letterboxd (export zip), Trackr JSON backup;
  export to JSON or CSV.
- **Friends**: add by username or invite code, activity feed with reactions and comments, friend profiles with
  Watch Together (+ "Pick one"), recommend titles to friends and a "Recommended to you" inbox.
- **Shared watchlists**: build lists with friends and let "Pick for us" choose tonight's title.
- **Year in review**: titles finished, hours, top rated and busiest month, shareable as an image.
- **"Up next" widget**: airing this week and continue watching on the home screen, with +1.
- **Links**: shared TMDB/AniList title links open in Trackr.
- **Profile & settings**: stats and charts, invite code, theme, sign out, delete account; About with TMDB, AniList and
  JustWatch attribution.
- **Updates**: opening the app checks GitHub for newer releases. The update dialog lists changes, shows download progress and offers to install the verified APK, since sideloaded apps get no store updates.

## Personalization, episodes and Movie Night

- Use the sliders in the Home header to reorder and hide sections. Swipe the feature art, hold a poster to edit your own tracking, or open **Mood & time** in Tonight’s Pick. Estimated runtimes use the ≈ symbol. Hidden Gems uses TMDB movie ratings and vote counts as a proxy for popularity. Seasonal anime uses AniList’s current quarter.
- In **Settings**, pick Cinema or Signal, a Signal accent, AMOLED black, spacing, haptics and a launcher icon.
- In **Episodes**, swipe right or tap a checkbox to mark through that episode. Undo or dismiss before saving. The guide uses the existing sequential count and excludes TV specials. Episode names and stills stay hidden until watched or revealed. Open an episode to discuss it with friends. The discussion number counts from the start of the title.
- TMDB supplies TV season details. AniList supplies anime connections, characters, studios and available streaming metadata. The anime episode guide requests the public MyAnimeList ID and page from Jikan over HTTPS without account credentials. Missing metadata leaves numbered rows usable. A filler indicator only appears when confirmed. Streaming availability and sub/dub release dates vary by region. Save confirmed dates in title details. These dates remain on the device until sign-out. **Leaving soon** shows saved deadlines within 30 days.
- **Profile** supports four favorites and a library banner. Save and share publishes the selection to accepted friends. Failed saves stay local until sign-out, and you can retry from Edit. The monthly calendar and share text use logged watch history. Credits summarize distinct titles from up to 200 recently updated watched entries with cached details. Friend taste match uses the average absolute difference on jointly rated titles, normalized across the 1–10 scale.
- In **Friends → Shared lists**, create a group, nominate titles via **Add to a shared list**, and open **Movie Night**. Members vote with swipes or buttons. A match requires everyone’s yes vote and at least two members. The owner can schedule one event per list. Refresh for the latest votes and schedule. Each attendee can add a copy to Calendar and set a reminder there. Calendar copies are independent of subsequent changes.
- The [Supabase workflow](supabase/README.md) deploys the Movie Night migration for votes, schedules, episode discussions and shared profile choices. The migration adds tables and policies without changing existing list entries. Run `supabase/tests/movie_night_test.sql` on a disposable instance to check membership, privacy and ownership. It rolls back on success.

## Setup

Trackr uses Kotlin, Jetpack Compose (Material 3), Hilt, Room and WorkManager. Supabase handles
authentication and sync. TMDB supplies movie and TV data, and AniList supplies anime data.

Requirements: JDK 17, Android SDK (platform 35, build-tools 35). `export ANDROID_HOME=/path/to/sdk`.

1. Create `local.properties` (gitignored) next to `settings.gradle.kts`:
   ```properties
   sdk.dir=/path/to/sdk
   TMDB_READ_TOKEN=<TMDB v4 read access token>
   SUPABASE_URL=https://<project-ref>.supabase.co
   SUPABASE_ANON_KEY=<anon/publishable key>
   GOOGLE_WEB_CLIENT_ID=<Google *Web* OAuth client id>
   ```
2. For a new Supabase project, apply the baseline through `20261102000001` in order, then follow the [database deployment guide](supabase/README.md) for newer migrations. Enable the **Google** provider (web client id + secret; leave
   *Skip nonce checks* off). `supabase/tests/rls_test.sql`, `social_test.sql` and `shared_lists_test.sql` verify RLS; each
   ends with an intentional error (`…_TESTS_PASSED`) so everything it creates is rolled back.
3. Google Cloud: OAuth consent screen (Testing) with your friends' Gmail addresses as test users; a **Web** client
   (redirect `https://<project-ref>.supabase.co/auth/v1/callback`) and an **Android** client for package `com.trackr.app`
   with the SHA-1 of `trackr.keystore`:
   `keytool -list -v -keystore trackr.keystore -alias trackr` (current: `E0:8D:BF:F4:3E:6D:FE:B6:75:47:FD:A9:16:1C:9A:8A:22:FA:9D:4E`).
4. Signing: `trackr.keystore` + `keystore.properties` (both gitignored) sign **debug and release** so the SHA-1 never changes.
   Keep a backup of the keystore – a new one means a new SHA-1 and an uninstall/reinstall.

## Build
```bash
./gradlew assembleDebug                 # debug APK
./gradlew testDebugUnitTest lintDebug   # unit tests + lint
./gradlew assembleRelease               # app/build/outputs/apk/release/trackr-release.apk (R8 + resource shrinking)
adb install -r app/build/outputs/apk/release/trackr-release.apk   # or copy the APK to the phone and sideload
```
CI (`.github/workflows/ci.yml`) runs the unit tests, lint and a debug build on every push and pull request.

Visual check without a device: `./gradlew testDebugUnitTest -Proborazzi.test.record=true` renders the screens to
`app/build/outputs/roborazzi/*.png` (Robolectric) to compare with the Stitch screenshots.

## Releasing
`.github/workflows/release.yml` builds the signed APK and publishes a GitHub release with it attached. One-time setup, under
**Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Value |
|---|---|
| `TMDB_READ_TOKEN`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_WEB_CLIENT_ID` | the same values as in `local.properties` |
| `KEYSTORE_BASE64` | `base64 -w0 trackr.keystore` (macOS: `base64 -i trackr.keystore`) |
| `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | the values from `keystore.properties` |

Then bump `versionCode`/`versionName` in `app/build.gradle.kts`, add `docs/release-notes/vX.Y.Z.md`, and either push a tag
(`git tag vX.Y.Z && git push origin vX.Y.Z`) or run **Actions → Release → Run workflow** with the tag. The log prints the
APK's signing SHA-1; it must match the one registered for the Android OAuth client.

## Known limitations
- Built and tested headlessly (CI and a VPS), never on an emulator: smoke-test Google sign-in, the R8 release build, the
  widget and network images on a phone before sharing a release.
- Google sign-in needs `GOOGLE_WEB_CLIENT_ID` baked in at build time; without it the button reports "not configured".
- The TMDB token and Supabase anon key are embedded in the APK (normal for client apps; the anon key is protected by RLS). Only
  sideload to people you trust, and rotate the TMDB token if it leaks.
- Only Google accounts listed as OAuth test users can sign in while the consent screen is in *Testing* mode.
- Genre breakdown isn't shown (genres aren't stored in the list); the profile shows a status breakdown and rating distribution.
  Screen time is an estimate (movie 2h, TV 45 min/ep, anime 24 min/ep).
- Home and Search show the last results saved on the phone when offline; title pages still need a connection.
- Your list syncs on open/refresh and pushes after changes (WorkManager, needs network). Friends' activity, reactions,
  comments, recommendations and shared lists update live (Supabase Realtime) only while their screen is open; there are no
  push notifications for social activity yet. Followers and email login are not implemented.
- Shared TMDB/AniList links aren't verified App Links (those domains aren't ours): Android 12+ opens them in Trackr only after
  Settings → *Open links in Trackr*.
- Trakt import isn't supported (no standard export; its API needs a registered client id).
- AniList is limited to ~80 requests/minute client-side; heavy browsing may briefly wait.
- Single-device-at-a-time editing is assumed; concurrent edits resolve last-write-wins by `updated_at` (device clocks matter).
