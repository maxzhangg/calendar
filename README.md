# Local First Calendar (Android MVP)

A local-first calendar app focused on remote-work scheduling across time zones.

## Implemented MVP scope

- Week view as primary screen (Sunday first, 24-hour timeline)
- Day view and month view
- Local event CRUD (offline)
- Event timezone selection using IANA TZID (e.g. `Asia/Shanghai`)
- UTC unified storage + local timezone rendering
- DST-aware event creation (invalid/ambiguous wall-time handling)
- Manual backup/restore with JSON file
- Theme settings (background + text color with readability guard)

## Project structure

- `app/src/main/java/com/localfirst/calendar/data`: entities, DAO, DB, repository, backup models
- `app/src/main/java/com/localfirst/calendar/util`: time engine, week layout, color helpers
- `app/src/main/java/com/localfirst/calendar/ui`: viewmodel + app root
- `app/src/main/java/com/localfirst/calendar/ui/screens`: week/day/month/settings screens
- `app/src/main/java/com/localfirst/calendar/ui/components`: event editor dialog

## Run in Android Studio

1. Open `D:\VSCode\VSCodeProject\calendar`.
2. Let Android Studio sync Gradle.
3. If prompted for JDK, use Android Studio bundled JDK (17+).
4. Select emulator or your Pixel 10 device.
5. Run app.

## Pixel 10 testing checklist

- Create event in `Asia/Shanghai` while device timezone is `America/Toronto`.
- Verify week/day/month views show converted local times correctly.
- Create overlapping events on same day and verify split columns.
- Create cross-day event (e.g. 23:30 to next day 01:00) and verify split rendering.
- Change device timezone and verify old events re-render without data rewrite.
- Export backup JSON from settings and import it back.
- Set very light background + light text and verify text color is auto-corrected.

## Notes

- Command-line Gradle execution may fail in this terminal environment due host constraints.
- Android Studio build/run on your machine/phone is the recommended validation path.
