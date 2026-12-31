# 05 - Phase 3 & 4 Notes: UI Layer (Compose + ViewModel + UDF) and App Shell

> Status: code written; NOT compiled/run on this machine (no JDK / Android SDK installed yet).
> ViewModel unit tests are JVM-only and should pass once a JDK 17 toolchain is available.

## 1. What was added

### `:core:designsystem` (theme only, no business types)
| File | Role |
| --- | --- |
| `theme/Color.kt` | Raw brand colors and status colors, kept in one file |
| `theme/Type.kt` | App-wide Material3 typography scale |
| `theme/Theme.kt` | `StudyTrackerTheme` - single theme entry point (light/dark) |
| `theme/StatusColors.kt` | `statusColor(name)` / `statusLabel(name)` - maps a status **name** to badge color and localized label |
| `res/values/strings.xml` | Status labels (`Not started`, `In progress`, `Done`) |

Why `statusColor` takes a `String` and not `StudyStatus`: `:core:designsystem`
must not depend on `:core:model`, otherwise the theme module would know business
concepts and every feature would drag the domain into UI primitives. Callers
pass `status.name`.

### `:feature:topics` (list screen)
| File | Role |
| --- | --- |
| `TopicsUiState.kt` | Immutable snapshot rendered by the screen |
| `TopicsViewModel.kt` | State holder; combines DB flow + transient error into one `StateFlow` |
| `TopicsScreen.kt` | `TopicsRoute` (stateful) + `TopicsScreen` (stateless) + `AddTopicForm` + `TopicCard` |
| `TopicsViewModelTest.kt` | JVM tests with an in-memory `FakeTopicRepository` |

### `:feature:topicdetail` (detail screen)
| File | Role |
| --- | --- |
| `TopicDetailUiState.kt` | Immutable snapshot: topic, notes, note draft, error |
| `TopicDetailViewModel.kt` | Merges `observeTopic` + `observeNotes` + local draft/error |
| `TopicDetailScreen.kt` | `TopicDetailRoute` + `TopicDetailScreen` |
| `TopicDetailViewModelTest.kt` | JVM tests: loading, missing topic, add note, blank note, status change |

### `:app` (shell + manual DI + navigation)
| File | Role |
| --- | --- |
| `StudyTrackerApplication.kt` | Creates the `AppContainer` once per process |
| `di/AppContainer.kt` | Manual DI graph: DB -> DAOs -> Repository -> UseCases |
| `ui/AppViewModelFactory.kt` | Builds ViewModels from container entries |
| `ui/StudyTrackerApp.kt` | `Routes` + `NavHost` (list -> detail), owns all navigation |
| `ui/MainActivity.kt` | Single activity: installs theme + `StudyTrackerApp` |

## 2. The UDF contract (the most important idea in this phase)

```
        event (lambda / method call)  ──────────────►
  Compose screen ───────────────► ViewModel ──► UseCase ──► Repository ──► Room
  Compose screen ◄─────────────── StateFlow ◄── Flow ◄──── Flow ◄────────── DAO
        ◄──────────────  state (immutable snapshot)
```

Rules enforced in code:
- **State flows down**: `TopicsScreen` receives `state: TopicsUiState` and renders it.
  It does not hold a copy of topics, does not call a repository, does not mutate anything.
- **Events flow up**: the screen receives lambdas (`onAddTopic`, `onStatusChange`,
  `onTopicClick`, `onBack`) and calls them. All real work happens in the ViewModel.
- **One state object per screen**: every piece of screen data (`isLoading`, list,
  error) comes from one `StateFlow<UiState>`, so the UI can never be half-updated.
- **Stateful vs stateless split**: `TopicsRoute` knows the ViewModel; `TopicsScreen`
  is a pure function of state + lambdas. The stateless part is the one you can
  preview and test without Android.

### What is allowed to be local UI state?
- `AddTopicForm` keeps the *draft* title/description with `rememberSaveable`.
  A draft is ephemeral input, not domain data: it disappears on submit and is
  not observed by anyone.
- `TopicDetailViewModel` keeps `noteDraft` in its state instead, because the
  detail screen wants the draft to survive rotation and to be cleared by the
  ViewModel after a successful save.
- Beginner pitfall: storing the loaded topic list in `remember { mutableStateOf(...) }`
  creates a second source of truth. It will drift from the database as soon as
  anything writes to Room. Never do that.

## 3. `SharingStarted.WhileSubscribed(5_000)`

Both ViewModels use:

```kotlin
.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TopicsUiState(),
)
```

- The Room `Flow` stays cold until the UI subscribes (via `collectAsStateWithLifecycle`).
- When the screen goes to the background, collection stops after 5 seconds,
  so an idle app is not querying the database for nobody.
- A quick rotation (under 5 s) does not restart the upstream query.
- `initialValue` is what the screen renders before the first database emission:
  `isLoading = true`.

## 4. Manual DI: why a container in `:app`

- Features do NOT know `AppContainer`. `TopicsViewModel` just asks for three use
  cases in its constructor. It could be constructed in a test with fakes.
- All wiring is in one readable file (`AppContainer`): the only place that knows
  `OfflineFirstTopicRepository` and Room exist together.
- `AppViewModelFactory` maps container entries to ViewModel constructors.
  `:app` is the only module allowed to import every other module.
- Swapping Room for another store later changes `AppContainer` + `:core:data`,
  not any ViewModel or composable.

## 5. Navigation

```
MainActivity -> StudyTrackerTheme -> StudyTrackerApp (NavHost)
    start: "topics"
        onTopicClick(id) -> navigate("topic/$id")
    "topic/{topicId}" (NavType.LongType)
        onBack -> popBackStack()
```

- Features expose callbacks (`onTopicClick`, `onBack`); they never import
  navigation. `:app` decides what a click means.
- `topicId` is a path argument parsed as `Long`, so the detail screen cannot be
  opened without an id.
- The detail destination's ViewModel is created by `viewModel(factory = ...)`
  inside the `composable` block, so it is scoped to that back stack entry and
  survives configuration changes.

## 6. Tests (JVM)

| Test | What it proves |
| --- | --- |
| `TopicsViewModelTest` | loading flips to false; topics from repository are rendered; valid add saves once; blank title never reaches repository and surfaces error that can be dismissed; status change updates the row |
| `TopicDetailViewModelTest` | topic + notes load; unknown id resolves to `topic == null`; add note clears draft; blank note keeps draft and reports error; status change updates topic |

Run with a JDK 17 available:

```bash
./gradlew :core:model:test :core:common:test :core:domain:test \
          :core:data:testDebugUnitTest \
          :feature:topics:testDebugUnitTest :feature:topicdetail:testDebugUnitTest
./gradlew :app:assembleDebug
```

## 7. Limitations of this round

- Still not compiled locally: no JDK / Android SDK on this machine. The code targets
  AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, compileSdk 35.
- Room entity/DAO code is unchanged from Phase 2.
- No instrumented UI tests yet (they need an emulator/device).
- No search / filtering yet - that is the Phase 5 maintainability test.

## 8. Next (Phase 5): the maintainability test

Add a "search topics by title" feature **touching only**:
1. `:core:domain` - a `SearchTopicsUseCase` (or query parameter on the existing one)
2. `:feature:topics` - a search field + filtered state

Expected: zero changes in `:core:database`, `:core:data`, `:app`, or the other
feature. If the change leaks into other modules, the dependency rules were broken.
