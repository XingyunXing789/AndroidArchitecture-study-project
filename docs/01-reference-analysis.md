# 01 - Reference Analysis: Now in Android

> Analysis target: https://github.com/android/nowinandroid
> Note: analyzed for architecture ideas only. No source code is copied into this repository.

## 1. What is it?

"Now in Android" (NIA) is Google's **official architecture sample app**. It is a real news feed
app about Android development: the user can browse "For You" articles, follow topics,
bookmark news, and search. Google uses it as the reference for how a modern Android app
"should" be built.

Why it matters for us: it demonstrates answers to the exact questions an architect must answer:

- How do I split a growing app into modules?
- Which layer owns business logic, data, and UI state?
- How do modules communicate without tangling into spaghetti?

## 2. Main features (functional view)

- For You feed: personalized article list
- Interests: follow/unfollow topics
- Bookmarks: save articles offline
- Search: query news by text
- Settings: theme, dark mode, dynamic color
- Offline-first: works without network; syncs when connectivity returns

## 3. Architecture (the part we actually study)

### 3.1 Layering (top → bottom)

| Layer | Responsibility | Depends on |
| --- | --- | --- |
| App layer | Single activity, navigation host, DI wiring | feature modules, core:ui |
| Feature layer | One screen-scope module per feature: ViewModel + Compose UI | core:ui, core:domain (or core:data) |
| Domain layer | Use cases: reusable business operations (pure Kotlin where possible) | core:model, core:data interfaces |
| Data layer | Repositories: the single source of truth for app data | core:network, core:database, core:datastore |
| Core infra | model, network, database, datastore, designsystem, common, testing | nothing app-specific |

### 3.2 Module map

- `app` - entry point: MainActivity, navigation graph, application class
- `core:model` - plain Kotlin data classes (domain models), **no Android dependencies**
- `core:common` - shared utilities: dispatchers, Result wrapper, extensions
- `core:designsystem` - the design system: reusable Compose components, icons, themes
- `core:ui` - shared UI pieces used by multiple features (list headers, etc.)
- `core:data` - repositories + app data layer facade. Features talk ONLY to this
- `core:network` - Retrofit/OkHttp, DTOs, mappers DTO -> domain model
- `core:database` - Room entities, DAOs, mappers entity -> domain model
- `core:datastore` - user preferences (settings, followed topics, bookmarks)
- `core:domain` - use cases (thin classes orchestrating repositories)
- `sync:sync` - WorkManager jobs that pull remote data into the local database
- `feature:*` - one module per screen (foryou, bookmarks, search, settings, ...)

### 3.3 Key architectural decisions (the "why")

1. **Offline-first, single source of truth.** The app reads ONLY from the local database
   (Room). The network is not read directly by the UI; a sync worker writes remote data
   INTO the database. UI observes the database reactively (Flow), so the screen updates
   itself when data changes.
2. **Repository hides everything.** Features never import DAOs or Retrofit services.
   They call a repository interface and get domain models. Swapping Room for something
   else would touch one module only.
3. **Unidirectional Data Flow (UDF).** UI events go up (user taps -> ViewModel),
   state goes down (StateFlow -> Compose recompose). State is never mutated from two places.
4. **Dependency rule.** Arrows point downward only: feature -> domain -> data -> infra.
   A core module must never know about features. This is what keeps the mess out.
5. **DTO != Entity != Domain model.** Each layer has its own shape: network DTO,
   database entity, and pure domain model, with small mapper functions between.
   It feels like boilerplate but it is what decouples the layers.

### 3.4 Data flow trace (For You screen)

1. `MainActivity` navigates to `ForYouScreen` (feature module)
2. `ForYouViewModel` asks `UserDataRepository` + `NewsRepository` for data
3. Repositories expose `Flow`-based queries backed by Room (local source of truth)
4. `SyncWorker` (background) fetches from network, maps DTOs, writes to Room
5. Room emits new data -> repository Flow emits -> ViewModel state updates -> UI recomposes

## 4. What we take, and what we change

| Take | Change / simplify |
| --- | --- |
| Module boundaries by responsibility | Fewer modules first (merge core:ui into designsystem) |
| Offline-first repository pattern | Simpler domain (study-planner style features) |
| UDF with ViewModel + StateFlow | Same, but smaller state models |
| Dependency rules (downward only) | Documented and enforced in reviews, not lint (for now) |
| DI with Hilt | Manual DI first (constructor injection), Hilt later if pain is felt |

Simplifying deliberately: a beginner must be able to hold the whole system in their head.
We scale up only when we feel the pain the big architecture solves.
