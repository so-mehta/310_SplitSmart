# SplitSmart — Sprint Report Draft: Christine's Contribution

## 1. Project Title and Authors

**Project A: SplitSmart**
**Team 06: The Piggly Wigglys (՞•Ꙫ•՞)**

| Author | USC email |
| --- | --- |
| Simra Zargar | szargar@usc.edu |
| Alex Reyes Aranda | reyesara@usc.edu |
| Rosycela Muniz | rosycela@usc.edu |
| Christine Jeong | jeongc@usc.edu |
| Somya Mehta | somyameh@usc.edu |

Verify names against Brightspace before submission.

## 2. Preface

This document describes the sprint plan, Christine's contribution to in-app payment reminders, draft daily scrum summaries, and the information needed for the team's final sprint review. SplitSmart is an Android application for tracking shared group expenses and payments. This sprint extends the app with payment reminders. Christine's updated responsibility is to let signed-in users view reminders they have received. Sending, reminder-card information, read/unread actions and persistent storage are assigned to the other team members as listed below.

The supplied target was November 30, 2026 at 11:59 PM, and the final due date is December 2, 2026 at 11:59 PM. This revised implementation and draft were prepared December 1; they do not establish that the work was completed before the November 30 target. Use the team's actual meeting dates and progress when submitting.

## 3. The Sprint Plan

### Product backlog

1. Receipt Management.
2. In-App Reminders.

### Sprint backlog

The updated assignment allocates the five reminder requirements below. Confirm the team's final sprint backlog before submitting; receipt tasks are not part of Christine's updated scope.

| Team member | Assigned reminder requirement |
| --- | --- |
| Alex | Users can send payment reminders to group members who owe them money. |
| Christine | Users can view reminders they have received. |
| Rosycela | Reminders display the sender, amount and associated group. |
| Simra | Users can mark reminders as read or unread. |
| Somya | Reminders are stored persistently. |

**Sprint goal:** deliver an integrated reminder flow in which one group member sends a valid payment reminder, its recipient can view it with the relevant information, and the selected read state survives reopening the application.

Christine's acceptance criteria:

- The reminders bell on Your groups opens the received-reminders screen.
- The screen uses the authenticated account rather than an arbitrary user ID supplied by navigation.
- The inbox lists that user's reminders across groups, newest first, including both read and unread records.
- Loading, no reminders, and failed retrieval have distinct states; Refresh and returning to the screen reload the inbox.
- Opening or refreshing the inbox does not automatically mark reminders read.
- Rosycela's existing ReminderAdapter/ReminderFormatter supply the card content rather than introducing a second display format.

### Christine's five work splits

| Split | Work | Local implementation |
| --- | --- | --- |
| 1 | Review updated requirements and shared API | Reused Alex's Reminder, ReminderRepository and ReminderService from latest main. |
| 2 | Add inbox navigation and screen layout | Bell opens ReceivedRemindersActivity with back navigation and a RecyclerView. |
| 3 | Retrieve the signed-in recipient's reminders | AccountService supplies the current user; service validates IDs and filters/sorts results; implemented the missing recipient query. |
| 4 | Handle screen states and reloads | Loading, empty, error and Refresh behavior, plus reload on resume. |
| 5 | Test and prepare integration handoff | Seven inbox unit tests, existing reminder regression tests, compile checks and manual checklist. |

## 4. Daily Scrums

These are **one-sentence drafts**, not evidence that meetings occurred. Adapt each to the actual progress and blockers at that meeting. Do not backdate the December 1 implementation or claim tests ran at earlier meetings. Other team members must supply their own summaries.

Participants, in the requested order: Rosycela Muniz, Alex Reyes Aranda, Somya Mehta, Christine Jeong, Simra Zargar (All).

| ID | Goal | Members | Location / day supplied | Start | End | Christine's one-sentence draft |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Brainstorm features | All | Old Annenberg / Wednesday; actual date: TBD | 10:30 AM | 11:30 AM | I reviewed my updated received-reminder requirement and the team's shared reminder model; today I will create the inbox screen, with the shared retrieval method still an integration dependency. |
| 2 | Incremental progress | All | Old Annenberg / Wednesday; actual date: TBD | 10:30 AM | 11:30 AM | I added navigation from the reminders bell to the inbox layout; today I will connect it to the signed-in user's reminders, with the repository's recipient lookup still needing implementation. |
| 3 | Incremental progress | All | Old Annenberg / Wednesday; actual date: TBD | 10:30 AM | 11:30 AM | I connected the inbox to recipient-specific retrieval and Rosycela's reminder cards; today I will handle loading, empty and error states, with no blocker to those local UI tasks. |
| 4 | Incremental progress | All | Old Annenberg / Wednesday; actual date: TBD | 10:30 AM | 11:30 AM | I added loading, empty, error and refresh behavior; today I will test sorting and recipient isolation, with full emulator testing still pending. |
| 5 | Incremental progress | All | Old Annenberg / Wednesday; actual date: TBD | 10:30 AM | 11:30 AM | I passed seven inbox tests and seventeen existing reminder tests plus Java and resource checks; today I will validate the integrated flow with the team, with the new branch's emulator run and read/unread integration still pending. |

For each meeting, add Rosycela's, Alex's, Somya's and Simra's one-sentence summaries alongside Christine's. The completed group document must contain all five participants' summaries, not only this table.

## 5. Sprint Review

**Review meeting date:** TBD.
**Start/end time:** TBD.
**Location:** TBD.
**Actual attendees:** TBD; fill from the review meeting.

The following is Christine's contribution draft for discussion, not a record that a review meeting has occurred.

### What has been done?

Christine implemented a received-reminders screen reached from the existing bell icon, authenticated recipient lookup, integration with the existing reminder cards, newest-first ordering, and loading/empty/error/refresh states. Viewing reminders leaves their read flags unchanged. Seven new unit tests and seventeen existing reminder tests passed through direct JUnit execution; all application Java sources passed a type check and Android resource compilation passed.

### What was planned but was not completed, and why?

The updated app was subsequently launched through Android Studio and the two-account send/receive, Refresh, inbox reopen and process-restart checks passed on December 1. Offline-error and rotation checks remain unexecuted. The team must still integrate and test Simra's read/unread actions and Somya's remaining storage methods. Those shared features are outside this completed received-inbox walkthrough; this result does not establish that the entire application is bug-free.

### What went well?

Reusing the latest shared model, sender and card adapter avoided parallel incompatible implementations. The new tests verify recipient isolation, unchanged read status, sorting, empty results and failed retrieval, while regression checks cover the existing sending/count/formatting behavior.

### What could be improved going forward?

Agree on the shared interfaces before coding, assign ownership of each repository method explicitly, communicate role changes early, and reserve time for a two-account emulator test before the sprint target. Reconcile source rules with the deployed rules before any future rule publication.

## Technical handoff and verification

Local branch: `feature/christine-received-reminders`, updated to origin/main `9aa627e`. Worktree: `SplitSmart-received-reminders`. This is separate from the earlier `feature/christine-reminder-state` implementation; do not merge that older branch wholesale into this one because its model and service signatures differ from the team's current API. No new branch has been pushed or merged in this session.

| File | Purpose |
| --- | --- |
| app/src/main/java/com/example/splitsmart/ui/reminder/ReceivedRemindersActivity.java | Inbox screen, lifecycle reload and Rosycela's adapter integration. |
| app/src/main/java/com/example/splitsmart/ui/reminder/ReceivedRemindersViewModel.java | Background retrieval for AccountService's signed-in user and atomic UI state. |
| app/src/main/res/layout/activity_received_reminders.xml | Toolbar, refresh, loading/status and reminder list. |
| app/src/main/java/com/example/splitsmart/ui/group/GroupListActivity.java | Replaces the unread-count placeholder with inbox navigation. |
| app/src/main/java/com/example/splitsmart/service/ReminderService.java | Adds getReceivedReminders without modifying sender/count behavior. |
| app/src/main/java/com/example/splitsmart/repository/firebase/FirebaseReminderRepository.java | Uses Somya's implementation from main unchanged after integration. |
| app/src/main/AndroidManifest.xml | Registers the inbox as non-exported. |
| app/src/main/res/values/strings.xml and res/drawable/ic_arrow_back.xml | Inbox text and navigation icon. |
| firestore.rules | Uses Somya's recipient access rules from main unchanged after integration. |
| app/src/test/java/com/example/splitsmart/service/ReceivedRemindersTest.java | Seven unit tests for viewing received reminders. |

**Somya:** your merged repository implementation and rules are retained unchanged; the inbox uses findByRecipient. **Simra:** attach read/unread controls to the inbox/card callback once the service update API is ready, then reload the inbox/badge. **Rosycela:** the screen already uses ReminderAdapter and ReminderFormatter. **Alex:** your sender and bell badge are retained; the bell now opens the inbox.

The previously published rules use the same recipientId query and data fields. No live Firebase rules were changed during this revised task. The local source read permission is narrower than the earlier deployed sender/recipient rules; the team should reconcile the combined rules, including recipient-only updates, before future deployment. Do not publish the source file blindly over other team changes.

### Automated results

Observed December 1, 2026: direct JUnit execution passed **24 tests** in ReceivedRemindersTest (7), ReminderServiceTest, ReminderUnreadCountTest and ReminderFormatterTest (17 combined). These are local unit/regression tests, not device or live-Firebase tests. Java compilation used cached Android/Firebase dependencies and temporary resource-symbol stubs; `aapt2 compile` validated Android resources. These checks do not establish that an APK was built or installed for this new branch.

Run the normal build and selected tests from this project folder:

```sh
bash gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*ReceivedRemindersTest' --tests '*ReminderServiceTest' --tests '*ReminderUnreadCountTest' --tests '*ReminderFormatterTest'
```

The new test cases verify: requested-recipient lookup, missing-recipient validation, empty results, both read states across groups without writes, newest-first/stable ordering without mutating input, excluding another recipient's record, and failure propagation rather than showing a false empty inbox.

### Manual integration checklist (results below)

1. Open SplitSmart-received-reminders in Android Studio, sync Gradle, build and run on an emulator.
2. Use an existing test group with Christine and Alex, and establish that Christine owes Alex money.
3. Sign in as Alex and send Christine a reminder using the existing balance screen action.
4. Sign in as Christine and tap the bell on Your groups; confirm the reminder appears using the sender/amount/group information supplied by Rosycela's card.
5. Leave/reopen the inbox and tap Refresh; verify the latest records are loaded newest first.
6. Check an account with no reminders sees the empty state, and another recipient's reminders are absent from Christine's inbox.
7. Turn off connectivity, tap Refresh and verify a loading/error state rather than a false success or empty inbox; restore connectivity and retry.
8. Rotate the screen, use Back to return to Your groups and reopen; confirm no crash and that merely viewing does not change the stored read flag.
9. After Simra/Somya finish their work, verify both read and unread reminders remain visible and that changes survive relaunch. Record actual results in the team report.

### Emulator-test attempt, December 1

Attempted to open the updated project through Android Studio. Its Open File or Project chooser displayed the correct project and Gradle files but left Open disabled; later Cancel and screenshot requests timed out. A command-line fallback using the installed Gradle distribution and a temporary Gradle home failed before compilation because the execution environment blocked the Gradle daemon's local server socket (`java.net.SocketException: Operation not permitted`). No new APK was produced or installed, no two-account reminder test was executed, and no test records were created during this attempt. This earlier blocker was subsequently resolved by the user opening/running the project in Android Studio; see the successful live checks below.

### Live emulator check — sender stage completed

Using adb with user authorization on emulator-5554 (Medium Phone API 36.0), confirmed the updated branch's app runs. The user signed in as Alex. The received inbox opened from the bell and showed `No reminders received yet.`. In the existing QA Balances Active group, the balance screen showed `Christine owes you $11.00`; tapped `Remind Christine` once and observed `Reminder sent to Christine for $11.00`. The sender's inbox remained empty afterward, confirming the sent reminder was not shown as received by Alex. The existing expenses and settlements were left unchanged. Christine's group account is `jeonc@usc.edu`. Recipient-side checks were subsequently completed below.


### Live emulator check — recipient stage completed, December 1, 2026

After the user signed in as Christine, the bell reported three new notifications. Opening Received reminders showed the newly sent `You owe Alex $11.00 in group "QA Balances Active"` card, timestamped December 1 at 2:43 PM, above two existing reminders from 12:13 AM. The two earlier reminders already existed; this walkthrough sent one reminder only.

| Device check | Observed result |
| --- | --- |
| Receive from another account | PASS — Alex's new $11.00 reminder appeared in Christine's inbox. |
| Card information | PASS — Alex, $11.00 and QA Balances Active were displayed. |
| Ordering | PASS — the newer reminder appeared above the two older records. |
| Refresh | PASS — all three records remained, with no additional rows. |
| Back and reopen inbox | PASS — the same three reminders loaded again. |
| Force-stop and relaunch app | PASS — the session restored automatically, and opening the inbox loaded the same three reminders. |
| Viewing preserves read status | PASS — all three cards remained Unread, and the bell remained at three new notifications. |
| Sender empty state | PASS — Alex's inbox remained empty before and after sending. |

No defect was observed in these checks. The restart check confirms reminder retrieval works across a process restart with the live database; it is not a comprehensive database durability or security audit. Offline errors, rotation and integrated read/unread actions were not exercised on the device. No expenses or settlements were changed. At the time of the device walkthrough, code and documentation remained local and uncommitted; no push or merge had been performed.


### Integration with latest main

Fetched origin/main at `9aa627e` before preparing publication. Resolved overlapping repository and rule edits by retaining Somya's merged versions unchanged, including update/findById and recipient-only access rules. Christine's inbox, service lookup, navigation and seven tests remain. The repository uses Firestore's default source behavior, which can fall back to cached records offline; the earlier server-only query was removed during integration. Device results above were obtained before this integration and are not a rerun of the combined APK. The selected 24 service/formatter JUnit tests were rerun against the integrated sources; the normal Gradle invocation was blocked by a cache lock write restriction before tests could run. A backup stash retains the pre-integration work. Publication status should be verified on GitHub separately.
