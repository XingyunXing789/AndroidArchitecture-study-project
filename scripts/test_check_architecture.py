#!/usr/bin/env python3
"""Self-tests for the architecture guard (`check_architecture.py`).

Why this exists: R1-R7 protect the module boundaries, but a guard with no
tests can silently break. A changed `settings.gradle.kts` format, a broken
regex, or a mis-parsed build file would report PASS while letting a real
violation into main. These tests run the real guard against an isolated copy
of the inputs (settings.gradle.kts, build.gradle.kts files, main Kotlin
sources) and inject exactly one violation at a time.

Stdlib only: no new dependencies, no network access, no writes inside the
working tree (all mutations happen in a TemporaryDirectory).
"""

from __future__ import annotations

import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
GUARD = ROOT / "scripts" / "check_architecture.py"
SETTINGS = ROOT / "settings.gradle.kts"

CORE_DOMAIN = pathlib.Path("core/domain")
CORE_DESIGNSYSTEM = pathlib.Path("core/designsystem")
FEATURE_TOPICS = pathlib.Path("feature/topics")
FEATURE_TOPICDETAIL = pathlib.Path("feature/topicdetail")
TOPICS_SCREEN = FEATURE_TOPICS / "src/main/kotlin/com/xingyun/studytracker/feature/topics/TopicsScreen.kt"


def module_dir(module: str) -> pathlib.Path:
    return pathlib.Path(*module.lstrip(":").split(":"))


def modules() -> list[str]:
    return re.findall(r'include\("(:[^"]+)"\)', SETTINGS.read_text(encoding="utf-8"))


def clone_guard_inputs(dest: pathlib.Path) -> None:
    """Copy only the files the guard reads, preserving relative paths."""
    scripts = dest / "scripts"
    scripts.mkdir(parents=True, exist_ok=True)
    shutil.copy2(GUARD, scripts / GUARD.name)
    shutil.copy2(SETTINGS, dest / SETTINGS.name)

    for module in modules():
        source = ROOT / module_dir(module)
        target = dest / module_dir(module)
        build_file = source / "build.gradle.kts"
        if build_file.is_file():
            target.mkdir(parents=True, exist_ok=True)
            shutil.copy2(build_file, target / build_file.name)

        kotlin_src = source / "src" / "main" / "kotlin"
        if kotlin_src.is_dir():
            for kt in kotlin_src.rglob("*.kt"):
                rel = kt.relative_to(kotlin_src)
                dst = target / "src" / "main" / "kotlin" / rel
                dst.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(kt, dst)


def append_text(path: pathlib.Path, text: str) -> None:
    with path.open("a", encoding="utf-8") as handle:
        handle.write(text)


def check_guard(mutate=None) -> subprocess.CompletedProcess[str]:
    with tempfile.TemporaryDirectory(prefix="arch-guard-test-") as tmp:
        dest = pathlib.Path(tmp)
        clone_guard_inputs(dest)
        if mutate is not None:
            mutate(dest)
        return subprocess.run(
            [sys.executable, str(dest / "scripts" / GUARD.name)],
            cwd=dest,
            capture_output=True,
            text=True,
            check=False,
        )


class ArchitectureGuardSelfTest(unittest.TestCase):
    def assert_rule_caught(self, rule: str, mutate) -> None:
        result = check_guard(mutate)
        self.assertEqual(result.returncode, 1, f"{rule} did not fail the guard:\n{result.stdout}")
        self.assertIn(f"[{rule}]", result.stdout, f"{rule} missing from guard output:\n{result.stdout}")

    def assert_guard_clean(self, mutate=None) -> None:
        result = check_guard(mutate)
        self.assertEqual(result.returncode, 0, f"guard unexpectedly failed:\n{result.stdout}\n{result.stderr}")
        self.assertIn("RESULT: PASS (0 violations)", result.stdout)

    def test_normal_path_clean_repository_passes(self) -> None:
        self.assert_guard_clean()

    def test_boundary_test_only_dependency_does_not_fail(self) -> None:
        # :core:testing is a test helper implementing the domain port; test-only
        # edges must stay outside the production dependency graph.
        def mutate(dest: pathlib.Path) -> None:
            append_text(
                dest / FEATURE_TOPICS / "build.gradle.kts",
                '    testImplementation(project(":core:data"))\n',
            )

        self.assert_guard_clean(mutate)

    def test_boundary_commented_hardcoded_text_does_not_fail(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(dest / TOPICS_SCREEN, '        // Text("commented out")\n')

        self.assert_guard_clean(mutate)

    def test_r1_foundation_module_dependency_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(
                dest / CORE_DESIGNSYSTEM / "build.gradle.kts",
                '    implementation(project(":core:domain"))\n',
            )

        self.assert_rule_caught("R1-foundation", mutate)

    def test_r2_domain_dependency_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(
                dest / CORE_DOMAIN / "build.gradle.kts",
                '    implementation(project(":core:database"))\n',
            )

        self.assert_rule_caught("R2-domain", mutate)

    def test_r3_feature_storage_dependency_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(
                dest / FEATURE_TOPICS / "build.gradle.kts",
                '    implementation(project(":core:database"))\n',
            )

        self.assert_rule_caught("R3-feature", mutate)

    def test_r4_storage_door_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(
                dest / FEATURE_TOPICDETAIL / "build.gradle.kts",
                '    implementation(project(":core:data"))\n',
            )

        self.assert_rule_caught("R4-storage-door", mutate)

    def test_r5_room_import_outside_database_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            probe = dest / CORE_DOMAIN / "src/main/kotlin/com/xingyun/studytracker/core/domain/GuardProbe.kt"
            probe.parent.mkdir(parents=True, exist_ok=True)
            probe.write_text("package com.xingyun.studytracker.core.domain\n\nimport androidx.room.Room\n", encoding="utf-8")

        self.assert_rule_caught("R5-room", mutate)

    def test_r6_android_import_in_pure_jvm_module_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            probe = dest / CORE_DOMAIN / "src/main/kotlin/com/xingyun/studytracker/core/domain/GuardProbe.kt"
            probe.parent.mkdir(parents=True, exist_ok=True)
            probe.write_text("package com.xingyun.studytracker.core.domain\n\nimport android.content.Context\n", encoding="utf-8")

        self.assert_rule_caught("R6-pure-jvm", mutate)

    def test_r7_hardcoded_composable_text_is_caught(self) -> None:
        def mutate(dest: pathlib.Path) -> None:
            append_text(dest / TOPICS_SCREEN, '        Text("Hardcoded copy")\n')

        self.assert_rule_caught("R7-string-resources", mutate)


if __name__ == "__main__":
    unittest.main(verbosity=2)
