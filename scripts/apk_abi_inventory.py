#!/usr/bin/env python3
"""Inventory native ABIs in an APK and optionally enforce required ABIs.

This uses only the Python standard library so it can run in GitHub Actions
without Android SDK or third-party Python packages.
"""
from __future__ import annotations

import argparse
import json
import sys
import zipfile
from pathlib import Path
from typing import Any


def inspect_apk_abis(apk_path: Path) -> dict[str, Any]:
    """Return native ABI folders and their shared-library filenames."""
    libraries: dict[str, set[str]] = {}
    try:
        with zipfile.ZipFile(apk_path) as apk:
            for entry in apk.namelist():
                parts = entry.split("/")
                if (
                    len(parts) == 3
                    and parts[0] == "lib"
                    and parts[1]
                    and parts[2].endswith(".so")
                    and parts[2] != ".so"
                ):
                    libraries.setdefault(parts[1], set()).add(parts[2])
    except (OSError, zipfile.BadZipFile) as exc:
        raise ValueError(f"Cannot read APK ZIP archive: {apk_path}: {exc}") from exc

    normalized = {
        abi: sorted(names)
        for abi, names in sorted(libraries.items())
    }
    return {
        "apk": str(apk_path),
        "abis": list(normalized),
        "libraries": normalized,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="APK file to inspect")
    parser.add_argument(
        "--require-abi",
        action="append",
        default=[],
        metavar="ABI",
        help="fail when this ABI folder is absent (may be repeated)",
    )
    parser.add_argument(
        "--json",
        dest="json_path",
        type=Path,
        help="also write the inventory as JSON to this path",
    )
    args = parser.parse_args(argv)

    try:
        report = inspect_apk_abis(args.apk)
    except ValueError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2

    missing = sorted(set(args.require_abi) - set(report["abis"]))
    report["required_abis"] = sorted(set(args.require_abi))
    report["missing_required_abis"] = missing

    rendered = json.dumps(report, indent=2, ensure_ascii=False)
    print(rendered)
    if args.json_path:
        args.json_path.parent.mkdir(parents=True, exist_ok=True)
        args.json_path.write_text(rendered + "\n", encoding="utf-8")

    if missing:
        print(
            "ERROR: APK is missing required native ABI(s): " + ", ".join(missing),
            file=sys.stderr,
        )
        return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
