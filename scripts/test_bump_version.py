#!/usr/bin/env python3
"""Unit tests for scripts/bump_version.py SemVer, monotonicity, idempotency, and lock safety."""

import tempfile
import unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import bump_version  # noqa: E402


class BumpVersionTests(unittest.TestCase):
    def _write_props(self, tmp: Path, name: str = "1.0.0", code: int = 7) -> Path:
        p = tmp / "version.properties"
        p.write_text(f"versionName={name}\nversionCode={code}\n", encoding="utf-8")
        return p

    def test_semver_progression_and_monotonic_version_code(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            props = self._write_props(Path(td), "1.0.0", 7)

            # 1.0.0 (7) -> 1.0.1 (8)
            _, v1, changed1 = bump_version.bump_with_lock(props, "patch")
            self.assertTrue(changed1)
            self.assertEqual((v1.version_name, v1.version_code), ("1.0.1", 8))

            # 1.0.1 (8) -> 1.0.2 (9)
            _, v2, changed2 = bump_version.bump_with_lock(props, "patch")
            self.assertTrue(changed2)
            self.assertEqual((v2.version_name, v2.version_code), ("1.0.2", 9))

            # 1.0.2 (9) -> 1.1.0 (10)
            _, v3, changed3 = bump_version.bump_with_lock(props, "minor")
            self.assertTrue(changed3)
            self.assertEqual((v3.version_name, v3.version_code), ("1.1.0", 10))

            # 1.1.0 (10) -> 2.0.0 (11)
            _, v4, changed4 = bump_version.bump_with_lock(props, "major")
            self.assertTrue(changed4)
            self.assertEqual((v4.version_name, v4.version_code), ("2.0.0", 11))

    def test_idempotent_rerun_and_expected_current_guard(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            props = self._write_props(Path(td), "1.0.0", 7)
            _, v1, changed1 = bump_version.bump_with_lock(
                props, "patch", expected_current_name="1.0.0", idempotent_target_name="1.0.1"
            )
            self.assertTrue(changed1)
            self.assertEqual((v1.version_name, v1.version_code), ("1.0.1", 8))

            # Rerunning CI job with same idempotent target must NOT bump to 1.0.2 / 9
            _, v_rerun, changed_rerun = bump_version.bump_with_lock(
                props, "patch", expected_current_name="1.0.0", idempotent_target_name="1.0.1"
            )
            self.assertFalse(changed_rerun)
            self.assertEqual((v_rerun.version_name, v_rerun.version_code), ("1.0.1", 8))

            # Wrong expected current without idempotent match raises ValueError
            with self.assertRaises(ValueError):
                bump_version.bump_with_lock(props, "patch", expected_current_name="1.0.0")

    def test_min_published_code_enforced(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            props = self._write_props(Path(td), "1.0.0", 7)
            _, next_info, _ = bump_version.bump_with_lock(props, "patch", min_published_code=10)
            self.assertEqual(next_info.version_name, "1.0.1")
            self.assertEqual(next_info.version_code, 11)

    def test_dry_run_does_not_mutate_file(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            props = self._write_props(Path(td), "1.0.0", 7)
            _, preview, changed = bump_version.bump_with_lock(props, "patch", dry_run=True)
            self.assertTrue(changed)
            self.assertEqual((preview.version_name, preview.version_code), ("1.0.1", 8))
            actual = bump_version.parse_version_properties(props)
            self.assertEqual((actual.version_name, actual.version_code), ("1.0.0", 7))

    def test_rejects_invalid_semver_or_reset_version_code(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            bad_semver = Path(td) / "bad_semver.properties"
            bad_semver.write_text("versionName=1.0\nversionCode=7\n", encoding="utf-8")
            with self.assertRaises(ValueError):
                bump_version.parse_version_properties(bad_semver)

            reset_code = Path(td) / "reset_code.properties"
            reset_code.write_text("versionName=1.0.0\nversionCode=1\n", encoding="utf-8")
            with self.assertRaises(ValueError):
                bump_version.parse_version_properties(reset_code)

    def test_concurrent_bumps_are_serialized_safely(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            props = self._write_props(Path(td), "1.0.0", 7)

            def do_patch(_: int) -> int:
                _, info, _ = bump_version.bump_with_lock(props, "patch")
                return info.version_code

            with ThreadPoolExecutor(max_workers=4) as pool:
                codes = list(pool.map(do_patch, range(6)))

            self.assertEqual(sorted(codes), [8, 9, 10, 11, 12, 13])
            final = bump_version.parse_version_properties(props)
            self.assertEqual((final.version_name, final.version_code), ("1.0.6", 13))


if __name__ == "__main__":
    unittest.main()
