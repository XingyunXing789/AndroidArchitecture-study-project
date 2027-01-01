# Phase 8 Notes - Working Like a Team of One

Phase 8 changes how the project runs, not just what it builds. The goal is
not a prettier contribution graph - it is practicing the workflow a real
team uses, because that workflow is itself an architecture skill: isolation
of changes, review before merge, and a release path users can actually
touch.

## 1. What was adopted, adjusted, discarded

Advice about "solo projects should use Issues/PRs/Reviews" was filtered
against this project's reality:

| Advice | Verdict | Reason |
| --- | --- | --- |
| Conventional Commits | adopt | Already in use since Phase 1 (`feat:`, `fix:`, `docs:`, `chore:`) |
| Issues as a real backlog | adopt | 7 issues created, all from the existing backlog. Nothing invented for the graph |
| Branch + PR for every change | adjust | Feature-sized work goes through a PR; docs and small fixes still push straight to main. Trunk-based development is also a professional norm |
| Self-review with a checklist | adopt | `.github/pull_request_template.md` now carries the checklist used in PR #8 |
| Deploy to Vercel/Netlify | adjust | Android has no web deploy. The equivalent is a GitHub Release with an installable APK (v0.1.0) |
| Mirror the same flow on Gitee | discard | Gitee stays a Chinese-content mirror; duplicating Issues/PRs there would be empty data |
| Pad the contribution graph | discard | The original advice warns against this too - empty issues and PRs read as data padding in an interview |

## 2. The first full loop: issue -> branch -> PR -> review -> merge

Issue #1 (edit topic title/description) became the first feature to travel
the whole path:

1. Design decisions were made before coding (timestamp refresh on edit,
   top-bar entry + dialog, validation identical to addTopic).
2. Branch `feature/edit-topic-details`, commit `feat: ... (Closes #1)`.
3. CI ran on the PR (the workflow's `pull_request` trigger), not just on
   main.
4. Self-review of the 14-file diff: only additive changes, confined to the
   expected modules (database -> domain -> data -> feature -> app), no
   cross-feature imports.
5. Merged as a merge commit; issue #1 auto-closed.

## 3. The feature itself: edit topic details

- `TopicDao.updateDetails(id, title, description, updatedAtMillis)` rewrites
  fields and stamps the timestamp in a single UPDATE.
- Port method `updateTopicDetails`; the repository validates exactly like
  `addTopic` and maps 0 updated rows to `AppError.TopicNotFound`.
- `UpdateTopicDetailsUseCase` trims and rejects blank titles early - the
  same convention as `AddTopicUseCase` (early friendly failure, defense in
  depth at the port).
- UI: an Edit button in the top bar opens a dialog that owns its draft
  fields as local UI state; the ViewModel only ever sees confirmed values.
  On success nothing is stored in the ViewModel - the database Flow
  re-emits and the screen redraws.
- One instructive bug during development: the first version of the use case
  did not match the project's own convention (no early blank check), and
  its test failed. The fix aligned it with `AddTopicUseCase`, proving the
  tests encode conventions, not just behavior.

Verification: 60 tests (up from 51), `:app:assembleDebug` green, guard PASS.

## 4. Release v0.1.0

`app-debug.apk` (9.3 MB) is attached to the GitHub Release for tag v0.1.0,
built from the merged main. This is the Android answer to "has actual
running results": anyone can install and run what the docs describe.

## 5. What stays open

Issues #2 (migration test), #3 (real-SQL escaping test), #4 (Compose UI
tests), #5 (second data source), and the screenshots half of the README
issue remain open - they are the Phase 9 backlog, not decoration.
