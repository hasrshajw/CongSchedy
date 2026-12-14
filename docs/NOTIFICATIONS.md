# Notifications & reminders

Everything lives in `notifications/`. Reminders are **OS alarms**, not app code that has to be running, so they
fire with the app closed for weeks, in Doze and in battery saver.

## How a reminder reaches the user

| Step | Where | What guarantees it |
|------|-------|--------------------|
| Schedule | `ReminderScheduler.setAlarm` | `setAlarmClock` (exempt from Doze / battery saver) → `setExactAndAllowWhileIdle` → `setAndAllowWhileIdle` (used while "Alarms & reminders" is not allowed) |
| Survive reboot / update / clock change | `BootReceiver` | `BOOT_COMPLETED`, `QUICKBOOT_POWERON` (HTC, Xiaomi…), `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, exact-alarm permission granted. Boot and update also **catch up** anything missed |
| Fire | `ReminderReceiver` | Wake lock + `goAsync()`, work off the main thread. The next occurrence is **re-armed first**, then the notification is built |
| Watchdog | `heartbeat` alarm (every 6 h) | Re-registers every alarm and catches up, in case one was lost |
| Show | `NotificationHelper` | Gen-Z copy falls back to plain text if it fails; channels are created before posting |
| Permissions screen | Settings → Permissions (`PermissionsScreen`, `AppPermissions`) | One place that shows the live status of notifications, "Alarms & reminders" and unrestricted battery, with a button to grant each |
| Exact permission (Android 12+) | `ExactAlarmPrompt` | Asks (at most weekly) for "Alarms & reminders" and upgrades saved reminders as soon as it is granted |

## Meeting reminders

`MeetingRepository` stores the midweek day/time, the Sunday time and the notes folder. `ReminderScheduler.scheduleMeetings`
registers four alarms (midweek/Sunday x before/after) whose timing is the pure `MeetingLogic`: **30 min before** the start
and **5 min after** it (6:00 -> 5:30 and 6:05). Both notifications carry `route=meeting` + the folder; `MainActivity` hands that
to `MeetingNav`, which switches to the Notes tab and `NotesScreen` selects the folder. The Home "Meeting today" card uses the
same path. An alarm for a meeting that was moved or removed since is ignored (`MeetingLogic.matchesStart`).

## Rules that keep it correct

- **Scheduling and cancelling build the same `Intent` (action + data URI)** (`personIntent` / `systemIntent`). If they differ,
  the system cannot match the `PendingIntent` and the cancel silently does nothing.
- Every alarm carries the visit time it was made for. If the person's visit has moved since, the alarm is ignored
  (`ReminderLogic.isScheduledTimeOutdated`).
- All timing decisions are pure functions in `ReminderLogic` and are unit-tested (`ReminderLogicTest`).
- A daily summary is delivered whenever its (user-chosen) time arrives; there is no fixed "before 11 AM" cut-off.

## What can still stop a reminder (outside the app's control)

- **Force stop** (Settings → App info → Force stop) cancels all of the app's alarms until the app is opened once.
- Some OEM "battery managers" (Xiaomi, Oppo, Vivo, Realme, OnePlus, Huawei) kill apps and remove their alarms when the app is
  swiped away. Users on those phones should allow auto-start / "no restrictions" battery for the app.
- Turning off "Alarms & reminders" or the notification permission / channel in system settings.
- `USE_EXACT_ALARM` (auto-granted) is restricted by Google Play to alarm-clock and calendar apps, so this app uses
  `SCHEDULE_EXACT_ALARM` plus the prompt above.

## Admin push notifications (FCM)

A browser admin panel in the separate repo `schedyin/notification-test` (hosted on Vercel) sends a push to the FCM topic `all_users`.
`MinistryApplication` subscribes this app (`com.harsha.schedy`) to that topic; other apps in the same Firebase project do
not, so they never receive these messages. The message carries a `notification` payload, so the system tray shows it when
the app is closed, and `MyFirebaseMessagingService` shows it when the app is open. The `fcm_default` channel is created at
startup (`AppNotifications.ensureChannel`). Android 13+ users still need to allow the notification permission.
See that repo's README for deployment.
