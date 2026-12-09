# Phase 08 — Reminders and Productivity

## Implemented in this checkpoint

- Android reminders and to-do entries are stored locally using the existing Android Keystore AES-256-GCM secure-storage adapter. Reminder titles and metadata are not stored as plaintext in the preferences payload.
- Users can create one-time, daily, and weekly reminders using a relative delay (1–525,600 minutes).
- Android AlarmManager schedules reminders with `setAndAllowWhileIdle`. Delivery is intentionally inexact to avoid requiring special exact-alarm access.
- Android 13+ notification permission is requested only when the user explicitly creates a reminder. If permission is denied, the reminder remains saved but Android may not display its notification.
- The app shows a daily productivity summary (completed today, due today, and pending), and supports editing task titles, marking tasks complete, and deleting tasks.
- Pending reminders are restored after device reboot. Recurring reminders schedule their next occurrence after delivery.
- Instrumentation tests cover encrypted save/load, absence of plaintext reminder titles in the encrypted preferences payload, and the reminder-count limit.

## Remaining work

- Run Android emulator instrumentation tests and verify notification delivery, reboot restore, recurrence, permission denial/grant, and battery-optimization behavior on real devices.
- Add calendar/date-time selection, snooze, richer task editing, categories, and localized Urdu/Hindi/English UI strings.
- Review recurrence edge cases around daylight-saving/time-zone changes and missed delivery.
- Add user-facing diagnostics for alarm scheduling failures and reminder recovery.

**Status: PARTIALLY COMPLETED.** Encrypted local reminders, one-time/daily/weekly inexact scheduling, notification permission flow, reboot restoration, daily summary, task title editing, completion, and deletion are implemented in the Android app. Emulator/device runtime verification and the remaining enhancements are pending.
