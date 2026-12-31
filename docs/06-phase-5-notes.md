# Phase 5 Notes: Audit, Search Feature, and Built-in Guardrails

This phase is different from earlier ones. Earlier phases added layers to the
app; this phase first looked for what was *missing or weak*, then fixed the
highest-value gaps.

## 1. Audit: gaps found before writing any code

| # | Gap | Evidence | Impact |
| --- | --- | --- | --- |
| 1 | No Gradle wrapper | no `gradlew`, `gradle/wrapper/` | nobody (including CI) could build the project |
| 2 | No CI | no `.github/workflows` | code and tests were never compiled or executed |
| 3 | Architecture rules only on paper | `docs/02` lists rules, nothing checks them | a feature could import Room and nobody would notice |
| 4 | No search | `TopicDao` only had `observeAll` | planned maintainability test unfinished |
| 5 | Test fake copied 3 times | 3 `FakeTopicRepository` files in test folders | every port change needs 3 edits, copies drift |
| 6 | Dead DAO method | `TopicDao.delete` was never called | misleading API surface |
| 7 | Raw exception messages reach the UI | `throwable.message ?: "Something went wrong"` | English technical text in snackbars, not testable as a contract |
| 8 | UI strings hardcoded in screens | `Text("Add topic")` etc. while `:core:designsystem` has `strings.xml` | no single place for copy, no localization path |
| 9 | Adding a note does not bump topic `updatedAtMillis` | `addNote` only inserts into `notes` | list ordered by `updated_at` stays stale after note writes |

Fixed in this phase: 1, 2, 3, 4, 5, 6.
Deliberately left for later (with reasons): 7, 8, 9.

## 2. What changed

### 2.1 Gradle wrapper
Added `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and
`gradle/wrapper/gradle-wrapper.properties` pinned to Gradle 8.10.2 (AGP 8.7.3
requires Gradle 8.9+). From now on every command uses `./gradlew`.

### 2.2 Continuous integration
`.github/workflows/ci.yml` runs on every push to `main`:

1. `python3 scripts/check_architecture.py` - architecture rules as a gate
2. unit tests for `:core:model`, `:core:common`, `:core:domain`,
   `:core:data`, `:feature:topics`, `:feature:topicdetail`
3. `:app:assembleDebug` - proves Compose + manifest + resources compile

This workflow is also the project's only real build verification, because the
development machine has no local JDK or Android SDK.

### 2.3 `:core:testing` - one fake instead of three
New pure-Kotlin module `:core:testing` holds the single
`FakeTopicRepository`. `:core:domain`, `:feature:topics` and
`:feature:topicdetail` depend on it via `testImplementation` only, so it never
enters the production graph.

Why it matters: the port now has a `searchTopics` method. With three copies
that would have been three edits, and forgetting one would only show up as a
compile error in that module's tests.

### 2.4 Search end-to-end (the maintainability test)

The change stayed inside the modules the blueprint said it should touch:

| Layer | File | Change |
| --- | --- | --- |
| Database | `TopicDao.search(query)` | `SELECT ... WHERE title LIKE ... OR description LIKE ...`, still a `Flow`, still ordered by `updated_at_millis DESC` |
| Port | `TopicRepository.searchTopics(query)` | contract addition, domain still knows nothing about SQL |
| Use case | `SearchTopicsUseCase` | trims the query; blank query delegates to `GetTopicsUseCase` (no filter) |
| Adapter | `OfflineFirstTopicRepository.searchTopics` | maps entities to domain models like every other read |
| ViewModel | `TopicsViewModel` | `searchQuery` is a `MutableStateFlow`; `flatMapLatest { searchTopics(it) }` switches the active flow; combined with the error channel into one `StateFlow` |
| UI | `TopicsScreen` | stateless search box bound to `state.searchQuery`; empty state distinguishes "no topics yet" from "no matches" |
| DI | `AppContainer`, `AppViewModelFactory` | wire `SearchTopicsUseCase` only |

`flatMapLatest` is the key detail: when a new keystroke arrives, the previous
query's upstream flow is cancelled, so an older slow emission can never
overwrite a newer result.

Not touched: `:core:model`, `:core:common`, `:core:designsystem`,
`:core:database` entities, `:feature:topicdetail`, `:app` navigation.

Dead code removed: `TopicDao.delete` (nothing called it; a delete feature will
add it back together with a port method and UI).

### 2.5 Architecture guard script
`scripts/check_architecture.py` reads `project(":...")` entries from
`build.gradle.kts` (ignoring test-only edges) and `import` lines under
`src/main/kotlin`, then checks six rules:

| Rule | Meaning |
| --- | --- |
| R1-foundation | `:core:model`, `:core:common`, `:core:designsystem` depend on no app module |
| R2-domain | `:core:domain` depends only on `:core:model` and `:core:common` |
| R3-feature | `:feature:*` depends only on model/common/domain/designsystem and never imports Room or `core.data`/`core.database` |
| R4-storage-door | only `:app` touches `:core:data`; only `:app` and `:core:data` touch `:core:database` |
| R5-room | `androidx.room` is imported only by `:core:database` |
| R6-pure-jvm | `:core:model`, `:core:common`, `:core:domain`, `:core:testing` have no `android.*` / `androidx.*` imports |

Run it with `python scripts/check_architecture.py`. It was verified both ways:
all rules pass now, and injecting a single `import androidx.room.Dao` into
`:feature:topics` makes R3 and R5 fail.

## 3. Backlog (known, not fixed yet)

- **Error taxonomy**: map `Result.Error` to a UI-level error type at the
  ViewModel boundary instead of showing raw exception messages.
- **String resources**: move screen copy into `strings.xml` so the same text
  rules apply everywhere.
- **Note timestamp**: adding a note should also bump the topic's
  `updated_at_millis` (repository-level transaction).
- **Delete**: expose delete in the port + UI (cascade already configured in
  the schema).
- **Compose UI tests**: ViewModel tests cover state, not rendering.

## 4. How to verify locally

```bash
python scripts/check_architecture.py
./gradlew :core:model:test :core:common:test :core:domain:test \
  :core:data:testDebugUnitTest \
  :feature:topics:testDebugUnitTest :feature:topicdetail:testDebugUnitTest
./gradlew :app:assembleDebug
```
