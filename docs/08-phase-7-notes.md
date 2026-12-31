# Phase 7 Notes - Wildcard-Safe Search and a Pinned Schema Contract

Phase 7 is a small round with a big theme: **close the gap between "we
documented a weakness" and "we fixed it"**, then protect the schema snapshot
that Phase 6 exported.

## 1. The audit that produced this phase

Re-reading the codebase after Phase 6 surfaced four findings:

| # | Finding | Severity | Action this phase |
| --- | --- | --- | --- |
| 1 | `%` and `_` typed into the search box act as SQL LIKE wildcards (documented as "acceptable" in Phase 5) | Real bug | Escaped properly, with tests |
| 2 | The exported schema JSON (`core/database/schemas/.../1.json`) has no test watching it | Guard gap | New schema contract test |
| 3 | CI did not run `:core:database` tests (the module had none) | CI gap | New tests + CI entry |
| 4 | Undefined ownership: who is responsible for escaping, which layer owns SQLite dialect knowledge | Design gap | Escaping lives in `:core:database` |

Finding 1 deserves emphasis because it shows why "it works" is not the same
as "it is correct": searching `100%` returned **every topic**, because LIKE
reads `%` as "any run of characters". Nobody would have noticed until a user
typed a percent sign, and the Phase 5 comment explicitly accepted the
behavior instead of fixing it.

## 2. Wildcard-safe search

Two halves, both required:

- `LikeEscape.escape(query)` in `:core:database/query` prefixes `\`, `%` and
  `_` with a backslash. `\` is escaped too - otherwise the user could inject
  an escape sequence of their own.
- The `TopicDao.search` SQL declares `ESCAPE '\'`, so an escaped character is
  matched literally.

The repository calls `topicDao.search(LikeEscape.escape(query))`. Ownership
is deliberate:

- Wildcard semantics are **SQLite dialect knowledge**, so the escape helper
  lives in `:core:database`, next to the query that consumes it.
- `:core:data` only calls it - no SQL knowledge leaks into the repository.
- `SearchTopicsUseCase` still just trims and delegates; the domain layer
  remains ignorant of SQL, as the dependency rule demands.

The contract is written twice on purpose: in `LikeEscape`'s doc ("callers
escape first, the SQL declares ESCAPE '\'") and in `TopicDao.search`'s doc
("the query MUST be pre-escaped"). A one-sided contract is how it gets
forgotten.

Tests:

- `LikeEscapeTest` - ordinary text unchanged, `%`/`_` escaped, `\` escaped
  first, plus a loop asserting **no unescaped wildcard survives** in any
  output.
- Two repository tests - the DAO receives the escaped string, and searching
  `100%` matches only the literal text (the fake DAO mimics `ESCAPE '\'` by
  stripping backslashes before a substring match).

## 3. The schema contract test

`SchemaContractTest` parses the exported `1.json` with Gson and pins the
invariants every future migration silently depends on:

- version is 1 and the tables are exactly `topics`, `notes`;
- `topics` has its five columns and an auto-generated `id`;
- `notes` has the `topic_id` foreign key to `topics` with **ON DELETE
  CASCADE** and the `index_notes_topic_id` index;
- `status` is declared `TEXT NOT NULL` in the CREATE statement (the mappers
  convert by name, so the storage type is part of their contract).

The test file documents its own lifecycle: if you change the schema on
purpose, bump the Room version, commit the new snapshot, then move these
assertions into a pinned contract for the old version. An accidental change
fails here on a plain JVM - not on a user's device after a bad migration.

## 4. CI

`:core:database:testDebugUnitTest` joins the unit-test list, so both new
test classes run on every push. The workflow comment already explains why CI
exists: this machine compiles nothing on its own; CI is the gate.

## 5. Verification

- 51 tests, 0 failures (up from 41: 4 LikeEscape, 4 schema contract, 2
  repository escaping)
- `:app:assembleDebug` still builds
- `scripts/check_architecture.py` - PASS, 0 violations

## 6. What is deliberately not here yet

- Robolectric/instrumented tests for the real SQL: the fake DAO mimics
  escaping, but only a device or Robolectric test can prove the actual query.
  Deferred until the project needs Android-framework tests at all.
- Migration tests (v1 -> v2): they need a second schema version to migrate
  from; the contract test is the foundation they will build on.
