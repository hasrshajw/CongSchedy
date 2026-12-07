# Midweek schedule sync

```
midweek_schedule/{scheduleId}                 name, status (draft|published), publishedAt
midweek_schedule/{scheduleId}/weeks/{weekId}  one small doc per week, `published` flag
meta_data/midweek_updates                     version, oldestVersion, changes[{v,type,action,scheduleId,weekId?}]
```

* App open: 1 read of `meta_data/midweek_updates`. Same version as saved -> stop.
* Otherwise the app replays entries with `v` > saved version and downloads only those documents.
  If its version is older than `oldestVersion` (or first install) it does one full download.
* Deletes and unpublishes are logged (`deleted` / `unpublished`); the phone removes the schedule and its weeks locally.
* Drafts are never logged and never readable by members (`status` / `published` checked in `firestore.rules`).
* Every admin write (data + log entry + version bump) is one Firestore transaction; the log keeps the last 50 entries.
* The phone saves the new version only after all documents were downloaded.

Admin page: `midweek.html` in the separate admin repo (schedyin/notification-test), same login as the push-notification page.
Rules: `firestore.rules` (put your admin email in `isAdmin()` before deploying).
