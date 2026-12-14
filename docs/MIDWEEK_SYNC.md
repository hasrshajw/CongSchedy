# Schedule sync (Midweek, Sunday, Field Service)

One sync engine (`data/ScheduleSync.kt`) serves all three meeting types. A type is only a `ScheduleKind`
(collection names + how a screen date is matched to an item). Each type has its **own** version counter,
so editing a Sunday meeting never makes phones re-check midweek.

| Type | Collection | Items | Meta doc | Date match |
|------|------------|-------|----------|------------|
| Midweek | `midweek_schedule/{id}` | `weeks/{weekId}` | `meta_data/midweek_updates` | same Mon-Sun week |
| Sunday | `sunday_schedule/{id}` | `meetings/{meetingId}` | `meta_data/sunday_updates` | same Mon-Sun week |
| Field service | `field_service_schedule/{id}` | `days/{dayId}` | `meta_data/field_service_updates` | exact date |

```
{collection}/{scheduleId}              name, status (draft|published), publishedAt, weekCount, firstDate, lastDate
{collection}/{scheduleId}/{items}/{id} one small doc per item, `published` flag, `date` (yyyy-MM-dd)
meta_data/{metaDoc}                    version, oldestVersion, changes[{v,type,action,scheduleId,weekId?}]
```

(`weekId` in the change log is the item id for every type.)

* App open: 1 read of the type's meta doc. Same version as saved -> stop.
* Otherwise the app replays entries with `v` > saved version and downloads only those documents.
  If its version is older than `oldestVersion` (or first install) it does one full download.
* Deletes and unpublishes are logged (`deleted` / `unpublished`); the phone removes the schedule and its items locally.
* Drafts are never logged and never readable by members (`status` / `published` checked in `firestore.rules`).
* Every admin write (data + log entry + version bump) is one Firestore transaction; the log keeps the last 50 entries.
* The phone saves the new version only after all documents were downloaded.
* Each meeting page: syncs when opened, pull down = the same sync, nothing for the date = **"No data found"**
  (`ui/meetings/SyncedBox.kt`). There is no sample data anywhere.

## Item fields

**Midweek week** - `date`, `chapters`, `opening{chairman,song,prayer}`,
`treasures{talk{title,conductor}, gems{conductor,roving}, reading{reader}}`,
`ministry[{title,minutes,conductor,assistant}]`,
`living{song, parts[{title,minutes,conductor,roving}], bibleStudy{conductor,reader,roving}}`, `closing{song,prayer}`.

**Sunday meeting** - `date`, `chairman`, `talk{title,speaker,congregation}`, `study{reader,roving1,roving2}`.
(The start time still comes from the phone's Meeting setup.)

**Field service day** - `date`, `time` ("HH:mm", optional, default 09:30), `conductor`, `place`, `territory`, `group`,
`openingPrayer`, `dailyText`, `groupsTerritory`, `closingPrayer`.

Blank fields are simply not shown.

## Adding another type

Add a `ScheduleKind` + `object XSyncRepository : ScheduleSync(kind)` in `ScheduleSync.kt`, init it in
`MinistryApplication`, write a pure `buildX(item: SyncedItem)` mapper, wrap the screen body in `SyncedBox`, add the rules block,
and add a type config to the admin page.

Admin pages: `midweek.html`, `sunday.html`, `field-service.html` in the separate admin repo (schedyin/notification-test), same login as the
push-notification page. Rules: `firestore.rules` (put your admin email in `isAdmin()` before deploying).

## Members (More tab)

Not a schedule, but the same version + change-log idea, so app open still costs **1 read** when nothing changed
(`data/MembersSync.kt`, `MembersSyncRepository`, prefs file `members_sync`).

```
members/{memberId}          name, role, group
meta_data/members_updates   version, oldestVersion, changes[{v, action: updated|deleted, memberId}]
```

* Members are added / edited / deleted on `members.html` (admin repo). Each write is one transaction: member doc + log entry + version bump.
* App open (and opening More > Members, and pull down) = the same sync as schedules: meta doc read, replay only newer entries, or one full download on first install.
* The list is cached locally, so it shows instantly and offline. Nothing on the server = **"No data found"**.
* `firestore.rules` has a `members` block: everyone can read, only admins write. Keep fields non-sensitive.

### Families

A family is the set of members with the same `familyId`. Its name is copied onto each member (`family`), so there is no extra collection or read:

```
members/{memberId}   name, role, group, familyId?, family?
```

Create / rename / delete a family on the admin site (Members > Families). That rewrites the affected member docs in one transaction
and logs each one, so phones get the change through the normal members sync.

## Signed-in users, linking, and what Meetings shows

The Google sign-in the app already has (Drive backup) is also signed in to Firebase Auth (`data/AccountRepository.kt`; the sign-in asks for an id token
using the `default_web_client_id` that google-services generates). The first time, the app creates:

```
users/{uid}   email, displayName, createdAt, memberId?
```

* The admin site (Members > Signed-up users, or Edit member > Linked email) sets `memberId` = the member that email belongs to. One email per member.
* The app reads its own `users/{uid}` on app open and on pull-to-refresh (1 read), and keeps `memberId` in prefs `account_link`.
* `firestore.rules`: a user can read / create their own record and update only `email` and `displayName`; `memberId` is admin-only. Other app users cannot read it.
  **Deploy the updated rules before using the Signed-up users tab.**
* Not linked = the Meetings tab asks the person to get linked. Sign-out clears the link on the phone.

### Parts are linked to members

On the Midweek and Sunday admin pages every "who" field is a dropdown of members (plus "Other" for a visiting speaker or a name not in Members).
A part is saved as the name (what the app shows; older data only has this) plus `<field>Id` = the member id, e.g. `opening.chairman` / `opening.chairmanId`,
`ministry[].conductor` / `conductorId`, `talk.speaker` / `speakerId`, `study.roving1` / `roving1Id`.

The Meetings tab (`ui/meetings/MeetingsScreen.kt`) uses only synced data:

* the weekly rows list the published meetings of the selected week (a week with nothing says "Nothing scheduled this week"),
* Assignments = every part in the next weeks whose member id is the signed-in member (Yours) or one of their family (Family);
  a part without an id is matched by exact name (case-insensitive) so schedules entered before this change still work,
* pull down = syncs the three schedule types, members, and the account link.
