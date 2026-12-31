# 04 - Phase 2 Notes: Data Layer (Room + Repository + Use Cases)

> Status: code written; NOT compiled/run on this machine (no JDK / Android SDK installed yet).
> Unit tests are JVM-only and should pass once a JDK 17 toolchain is available.

## 1. What was added

### `:core:database` (Room)
| File | Role |
| --- | --- |
| `entity/TopicEntity.kt` | `topics` table: id, title, description, status, updated_at_millis |
| `entity/NoteEntity.kt` | `notes` table: id, topic_id (FK -> topics.id, CASCADE), content, created_at_millis |
| `dao/TopicDao.kt` | `observeAll()`, `observeById()` (Flow), `insert()`, `updateStatus(): Int`, `delete()` |
| `dao/NoteDao.kt` | `observeByTopic()` (Flow), `insert()` |
| `StudyDatabase.kt` | Room database, version 1, no destructive fallback |
| `DatabaseFactory.kt` | single place that builds the DB from a `Context` |
| `mapper/DatabaseMappers.kt` | `TopicEntity <-> Topic`, `NoteEntity <-> Note` |

Design choices worth remembering:
- **Entities are not domain models.** `TopicEntity` only exists inside `:core:database`
  and `:core:data`. If a UI file ever imports `TopicEntity`, the architecture is leaking.
- **`updateStatus` returns rows updated (Int).** 0 means "topic does not exist",
  so the repository can report an error without an extra SELECT.
- **No destructive fallback.** A missing migration should fail loudly at development
  time instead of silently wiping a user's notes. Schema changes bump `version` and
  add a `Migration`.
- **Unknown status strings degrade safely** to `NOT_STARTED` in `parseStatus`.

### `:core:domain` (pure Kotlin, new port + use cases)
- `repository/TopicRepository.kt` - the **port** (interface) the domain owns.
- Use cases: `GetTopicsUseCase`, `ObserveTopicUseCase`, `ObserveNotesUseCase`,
  `AddTopicUseCase`, `UpdateTopicStatusUseCase`, `AddNoteUseCase`.
- `AddTopicUseCase` / `AddNoteUseCase` reject blank input early with `Result.Error`
  and never call the repository, so invalid data cannot even reach the database.

### `:core:data` (adapter)
- `OfflineFirstTopicRepository` implements `TopicRepository` using `TopicDao` /
  `NoteDao` + `TimeProvider` + `AppDispatchers`.
- Reads: DAO `Flow` mapped to domain models - the database is the single source of truth.
- Writes: run on `dispatchers.io`; exceptions become `Result.Error`, except
  `CancellationException` which is rethrown so cancellation still works.

## 2. The key architectural decision: dependency inversion

```
:core:domain  (pure Kotlin)          :core:data  (Android lib)
  TopicRepository  <---implements---  OfflineFirstTopicRepository
  UseCases hold a TopicRepository      holds TopicDao / NoteDao
```

Why the interface lives in `:core:domain` and NOT in `:core:data`:
- `:core:domain` is a Kotlin/JVM module and cannot depend on an Android library.
- `:core:model` already imports the use cases every layer cares about; keeping the
  contract next to the domain means the domain never knows Room exists.
- Swapping Room for a file or a remote API changes only `:core:data` (and its
  dependencies); no use case or ViewModel signature changes.

This is the classic **Ports & Adapters** (hexagonal) shape, and it also matches the
reference app's idea of keeping data-source types away from upper layers.

## 3. Fixed in this phase (Phase 1 leftovers)

- `:core:database` and `:core:data` were missing the `kotlin-android` plugin, so
  their `.kt` files would not have been compiled. Both now apply it with
  `jvmTarget = 17`.
- `:core:domain` used `Flow` without declaring `kotlinx-coroutines-core`; now
  declared explicitly (no relying on transitive dependencies).
- Added `kotlinx-coroutines-test` to the version catalog for JVM tests.

## 4. Data model (ER)

```
topics                              notes
------                              -----
id            PK  autogen           id              PK  autogen
title         TEXT not blank        topic_id        FK -> topics.id  (CASCADE, indexed)
description   TEXT                  content         TEXT not blank
status        TEXT (enum name)      created_at_millis INTEGER
updated_at_millis INTEGER
```

One topic has zero or more notes; deleting a topic deletes its notes.

## 5. Write path (one example: "mark topic done")

1. UI calls `UpdateTopicStatusUseCase(topicId, DONE)`.
2. Use case delegates to `TopicRepository.updateStatus`.
3. `OfflineFirstTopicRepository` switches to `dispatchers.io`, calls
   `TopicDao.updateStatus(id, "DONE", now)`.
4. Room updates the row and re-emits `observeAll()` / `observeById()` flows.
5. Repository maps new entities to domain `Topic`s; the ViewModel's `StateFlow`
   receives the new list; Compose recomposes.

No manual refresh anywhere in that chain.

## 6. Tests (JVM)

| Test | What it proves |
| --- | --- |
| `AddTopicUseCaseTest` | blank title never reaches the repository; valid call delegated once |
| `AddNoteUseCaseTest` | blank note rejected early; valid note delegated once |
| `OfflineFirstTopicRepositoryTest` | NOT_STARTED default, trimming, fixed time injection, entity->domain mapping, missing-topic error, blank note rejected by model invariant |

Run with a JDK 17 available:

```bash
./gradlew :core:model:test :core:common:test :core:domain:test :core:data:testDebugUnitTest
```

## 7. Next (Phase 3)

`Designsystem` theme + `:feature:topics` screen: ViewModel exposes one
`StateFlow<TopicsUiState>`, UI sends events up, repository flows push state down.
Manual DI container in `:app` wires `StudyDatabase -> DAOs -> OfflineFirstTopicRepository
-> UseCases -> ViewModel`.
