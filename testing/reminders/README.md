# Reminder persistence (Somya)

Payment reminders use the existing top-level Firestore `reminders` collection. Sending already
calls `save`; the completed repository methods reload a reminder by document ID, load a
recipient's inbox newest first, and persist its read flag. No Activity or process memory is
needed to retain reminders. `SplitSmartApp` already wires this repository into `ReminderService`.
The inbox screen and read/unread service/UI actions remain the other contributors' work.

## Stored format and integration

The document ID is `Reminder.reminderId`; fields are `groupId`, `groupName`, `senderId`,
`senderName`, `recipientId`, `amountCents` (integer cents), `createdAt` (epoch milliseconds),
and `read` (boolean). Preserve these names when implementing the inbox and read/unread actions.
Snapshots of names and amounts remain unchanged when profiles or balances later change.

- `save(Reminder)` assigns a Firestore ID if necessary and waits for the write to complete.
- `findById(id)` reloads all fields; a missing document returns null.
- `findByRecipient(userId)` queries that recipient across groups, returning an empty list if
  none exist. Sorting uses creation time descending, then document ID ascending for ties.
  Sorting locally avoids needing a new composite index.
- `update(Reminder)` writes **only** the read boolean to an existing document. It cannot create
  a missing reminder or overwrite its original details with a stale snapshot.
- Database errors propagate to the caller; services/ViewModels should handle them like other
  repository failures. Every repository call blocks and must run off the Android main thread.

Rules allow only the recipient to read/list their reminders and change their read flag. The
sender's existing creation rule is preserved. Sender/group/recipient/amount/name/time changes
and deletion are denied. Inbox and unread-count queries must constrain `recipientId` to the
signed-in user's ID. Reminders remain readable if the associated group is later deleted,
because their names and amount are stored in the reminder itself.

## Verification

Verified December 1, 2026: all 213 local JUnit tests (including nine new repository tests)
and all eight local Firestore persistence/rules tests passed.

From the project root, run the nine repository JUnit tests:

```bash
sh gradlew :app:testDebugUnitTest --tests '*FirebaseReminderRepositoryTest'
```

For the eight Firestore persistence/rules tests, install Node.js 22+ and Java 21+, then run:

```bash
cd testing/reminders
npm ci
npm test
```

The Firebase CLI starts a local Firestore emulator on port 8085. The suite uses the fake
`demo-splitsmart-reminders` project, never the team's live database. It loads the root
`firestore.rules` and checks server reads from fresh client contexts, read/unread persistence,
unread counts, recipient isolation, immutable fields, missing-document updates, retained
snapshots after group deletion, and denied deletes/overwrites. These tests exercise the actual
rules and Firestore SDK; the Java tests separately verify Android repository mapping and calls.
They do not constitute an Android force-stop/relaunch UI test.

## Publish the rules before testing the shared app

Committing this file or the Java changes does **not** publish Firestore rules. An authorized
team member must publish the updated root `firestore.rules` in Firebase Console, or run from
the project root after authenticating with the Firebase CLI:

```bash
npx --prefix testing/reminders firebase deploy --config firebase.json --only firestore:rules --project splitsmart-a42e9
```

Review the root rules before deployment, as this publishes that complete ruleset. No rules
are deployed and no live data is modified by either test command.

## Firebase references

- [Restricting fields on update](https://firebase.google.com/docs/firestore/security/rules-fields)
- [Testing rules with the local emulator](https://firebase.google.com/docs/rules/unit-tests)
