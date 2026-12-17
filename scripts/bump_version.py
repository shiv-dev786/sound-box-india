#!/usr/bin/env python3
"""
Controlled Semantic Versioning & monotonic Android versionCode manager for Sound Box India.

Single source of truth: <repo-root>/version.properties
Format:
  versionName=MAJOR.MINOR.PATCH
  versionCode=INT (>= 1)

Safety guarantees:
  - Never invoked automatically by debug builds.
  - Exclusive file lock protects against concurrent bumps.
  - Atomic temp-file + os.replace prevents partial/corrupted writes.
  - Idempotency (--idempotent-for-version) prevents double increments on CI reruns.
  - Strictly preserves monotonic versionCode (+1 per release).
"""

from __future__ import annotations

import argparse
import fcntl
import os
import re
import sys
import tempfile
from dataclasses import dataclass
from pathlib import Path
from typing import Optional

SEMVER_PATTERN = re.compile(r"^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$")
MIN_SUPPORTED_VERSION_CODE = 7


@dataclass(frozen=True)
class VersionInfo:
    version_name: str
    version_code: int

    @property
    def major_minor_patch(self) -> tuple[int, int, int]:
        m = SEMVER_PATTERN.match(self.version_name)
        if not m:
            raise ValueError(f"Invalid semantic versionName '{self.version_name}' (expected MAJOR.MINOR.PATCH)")
        return int(m.group(1)), int(m.group(2)), int(m.group(3))

    @property
    def git_tag(self) -> str:
        return f"v{self.version_name}"


def parse_version_properties(path: Path) -> VersionInfo:
    if not path.is_file():
        raise FileNotFoundError(f"Missing version properties file: {path}")

    values: dict[str, str] = {}
    for line_no, raw_line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        stripped = raw_line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        if "=" not in stripped:
            raise ValueError(f"Malformed line {line_no} in {path}: {raw_line!r}")
        k, v = stripped.split("=", 1)
        values[k.strip()] = v.strip()

    ver_name = values.get("versionName", "")
    ver_code_raw = values.get("versionCode", "")
    if not SEMVER_PATTERN.match(ver_name):
        raise ValueError(
            f"Invalid versionName '{ver_name}' in {path}. Must match MAJOR.MINOR.PATCH without leading zeros."
        )
    if not re.fullmatch(r"\d+", ver_code_raw):
        raise ValueError(f"Invalid versionCode '{ver_code_raw}' in {path}. Must be a positive integer.")
    ver_code = int(ver_code_raw)
    if ver_code < MIN_SUPPORTED_VERSION_CODE:
        raise ValueError(
            f"versionCode ({ver_code}) in {path} cannot be less than minimum preserved baseline ({MIN_SUPPORTED_VERSION_CODE})."
        )
    return VersionInfo(version_name=ver_name, version_code=ver_code)


def compute_next_version(current: VersionInfo, level: str) -> VersionInfo:
    major, minor, patch = current.major_minor_patch
    if level == "patch":
        next_name = f"{major}.{minor}.{patch + 1}"
    elif level == "minor":
        next_name = f"{major}.{minor + 1}.0"
    elif level == "major":
        next_name = f"{major + 1}.0.0"
    else:
        raise ValueError(f"Unsupported bump level '{level}'. Expected: patch, minor, or major.")
    return VersionInfo(version_name=next_name, version_code=current.version_code + 1)


def write_version_properties_atomic(path: Path, info: VersionInfo) -> None:
    # Validate before writing
    _ = info.major_minor_patch
    if info.version_code < MIN_SUPPORTED_VERSION_CODE:
        raise ValueError(f"Refusing to write non-monotonic versionCode={info.version_code}")

    content = (
        "# Single source of truth for Sound Box India release versioning.\n"
        "# Version naming follows Semantic Versioning: MAJOR.MINOR.PATCH\n"
        "# versionCode is a separate internal monotonically increasing Android identifier.\n"
        "# Do NOT increment on ordinary debug builds. Use scripts/bump_version.py for releases.\n"
        f"versionName={info.version_name}\n"
        f"versionCode={info.version_code}\n"
    )
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(prefix=".version_props_", suffix=".tmp", dir=str(path.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as fh:
            fh.write(content)
            fh.flush()
            os.fsync(fh.fileno())
        os.replace(tmp_name, path)
    except Exception:
        try:
            os.unlink(tmp_name)
        except OSError:
            pass
        raise


def update_changelog(changelog_path: Path, next_info: VersionInfo, summary: str) -> bool:
    if not changelog_path.is_file():
        return False
    text = changelog_path.read_text(encoding="utf-8")
    header_marker = f"## v{next_info.version_name} (versionCode {next_info.version_code})"
    if header_marker in text:
        return False

    bullet_line = f"- {summary.strip()}" if summary.strip() else "- Maintenance and stability improvements."
    section = f"{header_marker}\n\n{bullet_line}\n\n"
    lines = text.splitlines(keepends=True)
    insert_idx = 0
    for idx, line in enumerate(lines):
        if line.startswith("## "):
            insert_idx = idx
            break
    else:
        insert_idx = len(lines)

    new_text = "".join(lines[:insert_idx]) + section + "".join(lines[insert_idx:])
    fd, tmp_name = tempfile.mkstemp(prefix=".changelog_", suffix=".tmp", dir=str(changelog_path.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as fh:
            fh.write(new_text)
            fh.flush()
            os.fsync(fh.fileno())
        os.replace(tmp_name, changelog_path)
    except Exception:
        try:
            os.unlink(tmp_name)
        except OSError:
            pass
        raise
    return True


def bump_with_lock(
    props_path: Path,
    level: str,
    *,
    min_published_code: int = 0,
    expected_current_name: Optional[str] = None,
    idempotent_target_name: Optional[str] = None,
    dry_run: bool = False,
    changelog_path: Optional[Path] = None,
    changelog_note: str = "",
) -> tuple[VersionInfo, VersionInfo, bool]:
    """
    Returns (previous_info, resulting_info, changed).
    """
    lock_path = props_path.with_suffix(".properties.lock")
    lock_path.parent.mkdir(parents=True, exist_ok=True)
    with open(lock_path, "w", encoding="utf-8") as lock_fh:
        fcntl.flock(lock_fh.fileno(), fcntl.LOCK_EX)
        try:
            current = parse_version_properties(props_path)

            if idempotent_target_name and current.version_name == idempotent_target_name:
                # Safe CI rerun guard: target release version already committed.
                if min_published_code > 0 and current.version_code <= min_published_code:
                    raise ValueError(
                        f"Current versionCode ({current.version_code}) is not strictly higher than published ({min_published_code})."
                    )
                return current, current, False

            if expected_current_name and current.version_name != expected_current_name:
                raise ValueError(
                    f"Expected current versionName '{expected_current_name}', found '{current.version_name}'. Refusing non-idempotent bump."
                )

            next_info = compute_next_version(current, level)
            while min_published_code > 0 and next_info.version_code <= min_published_code:
                next_info = VersionInfo(
                    version_name=next_info.version_name,
                    version_code=next_info.version_code + 1,
                )

            if not dry_run:
                write_version_properties_atomic(props_path, next_info)
                if changelog_path is not None:
                    update_changelog(changelog_path, next_info, changelog_note)

            return current, next_info, True
        finally:
            fcntl.flock(lock_fh.fileno(), fcntl.LOCK_UN)


def main(argv: Optional[list[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Sound Box India release version manager")
    parser.add_argument(
        "--file",
        default=str(Path(__file__).resolve().parent.parent / "version.properties"),
        help="Path to version.properties",
    )
    sub = parser.add_subparsers(dest="command", required=True)

    sub.add_parser("validate", help="Validate version.properties syntax and bounds")
    sub.add_parser("print", help="Print key=value version metadata")

    bump_p = sub.add_parser("bump", help="Increment semantic versionName and monotonic versionCode")
    bump_p.add_argument("--level", choices=("patch", "minor", "major"), required=True)
    bump_p.add_argument("--min-published-code", type=int, default=0)
    bump_p.add_argument("--expected-current", default=None)
    bump_p.add_argument("--idempotent-target", default=None)
    bump_p.add_argument("--dry-run", action="store_true")
    bump_p.add_argument("--update-changelog", action="store_true")
    bump_p.add_argument("--note", default="Bug fixes, stability improvements, and offline reliability enhancements.")

    args = parser.parse_args(argv)
    props_path = Path(args.file)

    if args.command == "validate":
        info = parse_version_properties(props_path)
        print(f"OK: versionName={info.version_name} versionCode={info.version_code} tag={info.git_tag}")
        return 0

    if args.command == "print":
        info = parse_version_properties(props_path)
        print(f"versionName={info.version_name}")
        print(f"versionCode={info.version_code}")
        print(f"gitTag={info.git_tag}")
        return 0

    if args.command == "bump":
        changelog = props_path.parent / "CHANGELOG.md" if args.update_changelog else None
        prev, nxt, changed = bump_with_lock(
            props_path,
            args.level,
            min_published_code=args.min_published_code,
            expected_current_name=args.expected_current,
            idempotent_target_name=args.idempotent_target,
            dry_run=args.dry_run,
            changelog_path=changelog,
            changelog_note=args.note,
        )
        status = "DRY-RUN" if args.dry_run else ("BUMPED" if changed else "UNCHANGED (idempotent)")
        print(
            f"{status}: {prev.version_name} (code {prev.version_code}) -> "
            f"{nxt.version_name} (code {nxt.version_code}) tag={nxt.git_tag}"
        )
        return 0

    return 1


if __name__ == "__main__":
    sys.exit(main())
