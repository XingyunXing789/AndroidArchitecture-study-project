#!/usr/bin/env python3
"""Executable architecture rules for the Study Tracker project.

The dependency rules in docs/02-architecture-blueprint.md used to exist only
on paper, so nothing stopped a feature module from importing Room or another
feature. This script turns every rule into a check that runs locally and in CI.

It reads two things:
  1. `project(":...")` entries in each module's build.gradle.kts  -> module graph
  2. `import ...` lines under each module's src/main/kotlin       -> code graph

Exit code 0 means all rules pass; exit code 1 prints every violation.
"""

from __future__ import annotations

import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent

ANDROID_IMPORT_PREFIXES = ("android.", "androidx.")
PURE_JVM_MODULES = (":core:model", ":core:common", ":core:domain", ":core:testing")
FOUNDATION_MODULES = (":core:model", ":core:common", ":core:designsystem")
FEATURE_ALLOWED_DEPS = {":core:model", ":core:common", ":core:domain", ":core:designsystem"}
DOMAIN_ALLOWED_DEPS = {":core:model", ":core:common"}


def parse_modules() -> list[str]:
    text = (ROOT / "settings.gradle.kts").read_text(encoding="utf-8")
    return re.findall(r'include\("(:[^"]+)"\)', text)


def module_dir(module: str) -> pathlib.Path:
    return ROOT.joinpath(*module.lstrip(":").split(":"))


def project_deps(module: str) -> set[str]:
    """Main-source project dependencies only.

    Test-only edges (testImplementation / androidTestImplementation) are
    ignored on purpose: :core:testing is a test helper that implements the
    domain port, so it must be allowed to sit beside the production graph
    without creating a cycle in it.
    """
    build_file = module_dir(module) / "build.gradle.kts"
    if not build_file.exists():
        return set()
    text = build_file.read_text(encoding="utf-8")
    result: set[str] = set()
    for line in text.splitlines():
        stripped = line.strip()
        if stripped.startswith(("testImplementation", "androidTestImplementation", "//")):
            continue
        result.update(re.findall(r'project\("(:[^"]+)"\)', line))
    return result


def source_imports(module: str) -> list[tuple[str, str, int]]:
    """Returns (imported_name, relative_file, line_number) for src/main only."""
    src = module_dir(module) / "src" / "main" / "kotlin"
    if not src.exists():
        return []
    found: list[tuple[str, str, int]] = []
    for path in sorted(src.rglob("*.kt")):
        rel = path.relative_to(ROOT).as_posix()
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            match = re.match(r"\s*import\s+([A-Za-z0-9_.*]+)", line)
            if match:
                found.append((match.group(1), rel, number))
    return found


def source_lines(module: str) -> list[tuple[str, int, str]]:
    """Returns (relative_file, line_number, text) for src/main Kotlin sources."""
    src = module_dir(module) / "src" / "main" / "kotlin"
    if not src.exists():
        return []
    found: list[tuple[str, int, str]] = []
    for path in sorted(src.rglob("*.kt")):
        rel = path.relative_to(ROOT).as_posix()
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            found.append((rel, number, line))
    return found


# Matches Compose calls that render a hardcoded literal, e.g. Text("Add topic")
# or Text(text = "No notes yet."). Copy must come from stringResource(R.string.*).
HARDCODED_TEXT = re.compile(r'\bText\(\s*(?:text\s*=\s*)?"')


def main() -> int:
    modules = parse_modules()
    deps = {module: project_deps(module) for module in modules}
    imports = {module: source_imports(module) for module in modules}
    violations: list[str] = []
    checks: list[tuple[str, str]] = []

    def fail(rule: str, message: str) -> None:
        violations.append(f"[{rule}] {message}")

    # R1: foundation modules depend on nothing inside the app.
    for module in FOUNDATION_MODULES:
        unexpected = deps[module] - {":core:model", ":core:common"}
        if module == ":core:model":
            unexpected = deps[module]
        if module == ":core:designsystem":
            unexpected = deps[module]
        for dep in sorted(unexpected):
            fail("R1-foundation", f"{module} must not depend on {dep}")
    checks.append(("R1-foundation", "model/common/designsystem depend on no app module"))

    # R2: domain depends only on model + common.
    for module in (":core:domain",):
        unexpected = deps[module] - DOMAIN_ALLOWED_DEPS
        for dep in sorted(unexpected):
            fail("R2-domain", f"{module} must not depend on {dep}")
    checks.append(("R2-domain", "domain depends only on model and common"))

    # R3: features may only depend on core model/common/domain/designsystem.
    for module in modules:
        if not module.startswith(":feature:"):
            continue
        unexpected = deps[module] - FEATURE_ALLOWED_DEPS
        for dep in sorted(unexpected):
            fail("R3-feature", f"{module} must not depend on {dep}")
        for name, rel, line in imports[module]:
            if name.startswith("androidx.room") or ".core.database." in name or ".core.data." in name:
                fail("R3-feature", f"{rel}:{line} imports {name}")
    checks.append(("R3-feature", "features never see Room, database or data internals"))

    # R4: persistence is reachable only through the allowed edges.
    data_dependents = {m for m in modules if ":core:data" in deps[m]}
    database_dependents = {m for m in modules if ":core:database" in deps[m]}
    for module in sorted(data_dependents - {":app"}):
        fail("R4-storage-door", f"{module} must not depend on :core:data (only :app may)")
    for module in sorted(database_dependents - {":app", ":core:data"}):
        fail("R4-storage-door", f"{module} must not depend on :core:database (only :app/:core:data may)")
    checks.append(("R4-storage-door", "only :app touches :core:data, only :app/:core:data touch :core:database"))

    # R5: Room annotations stay inside :core:database.
    for module in modules:
        if module == ":core:database":
            continue
        for name, rel, line in imports[module]:
            if name.startswith("androidx.room"):
                fail("R5-room", f"{rel}:{line} imports {name}")
    checks.append(("R5-room", "androidx.room is imported only by :core:database"))

    # R6: pure Kotlin modules never import the Android framework.
    for module in PURE_JVM_MODULES:
        for name, rel, line in imports[module]:
            if name.startswith(ANDROID_IMPORT_PREFIXES):
                fail("R6-pure-jvm", f"{rel}:{line} imports {name}")
    checks.append(("R6-pure-jvm", "model/common/domain/testing have zero Android imports"))

    # R7: user-facing copy lives in string resources, never in composables.
    for module in modules:
        if not (module.startswith(":feature:") or module == ":app"):
            continue
        for rel, line_number, line in source_lines(module):
            stripped = line.strip()
            if stripped.startswith(("//", "*")):
                continue
            if HARDCODED_TEXT.search(line):
                fail("R7-string-resources", f"{rel}:{line_number} renders a hardcoded string literal")
    checks.append(("R7-string-resources", "feature/app composables read copy from string resources"))

    # Report
    print("Architecture guard")
    print(f"  modules : {len(modules)}")
    print(f"  rules   : {len(checks)}")
    print()
    for rule, description in checks:
        status = "FAIL" if any(v.startswith(f"[{rule}]") for v in violations) else "PASS"
        print(f"  [{status}] {rule}: {description}")
    print()
    print("Module dependency edges:")
    for module in modules:
        targets = ", ".join(sorted(deps[module])) or "(none)"
        print(f"  {module:<20} -> {targets}")
    print()
    if violations:
        print(f"VIOLATIONS ({len(violations)}):")
        for violation in violations:
            print(f"  - {violation}")
        return 1
    print("RESULT: PASS (0 violations)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
