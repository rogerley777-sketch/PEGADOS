#!/usr/bin/env python3
"""Validate a PEGADOS CORE SQLite backup and atomically restore it to an explicit path."""
import os
from contextlib import closing
import sqlite3
import tempfile
from pathlib import Path

source_value = os.environ.get("PEGADOS_CORE_RESTORE_SOURCE")
destination_value = os.environ.get("PEGADOS_CORE_RESTORE_DEST")
if not source_value or not destination_value:
    raise SystemExit(
        "Set PEGADOS_CORE_RESTORE_SOURCE and PEGADOS_CORE_RESTORE_DEST explicitly."
    )

source = Path(source_value).expanduser().resolve()
destination = Path(destination_value).expanduser().resolve()
if not source.is_file():
    raise SystemExit("Restore source backup does not exist.")
if source == destination:
    raise SystemExit("Restore source and destination must be different paths.")
if destination.exists() and destination.is_dir():
    raise SystemExit("Restore destination must be a file path, not a directory.")

destination.parent.mkdir(parents=True, exist_ok=True)
fd, temporary_name = tempfile.mkstemp(
    prefix=".pegados-restore-", suffix=".tmp", dir=str(destination.parent)
)
os.close(fd)
temporary = Path(temporary_name)

try:
    # Refuse corrupt or unreadable backups before touching the destination.
    # as_uri() safely encodes spaces and special characters in the source path.
    source_uri = source.as_uri() + "?mode=ro"
    # sqlite3 connection context managers commit/rollback but do not close.
    with closing(sqlite3.connect(source_uri, uri=True, timeout=30)) as src:
        integrity = src.execute("PRAGMA integrity_check").fetchone()
        if not integrity or integrity[0] != "ok":
            raise RuntimeError("Restore source failed SQLite integrity_check.")
        with closing(sqlite3.connect(str(temporary), timeout=30)) as dst:
            src.backup(dst)
            restored = dst.execute("PRAGMA integrity_check").fetchone()
            if not restored or restored[0] != "ok":
                raise RuntimeError("Restored database failed SQLite integrity_check.")

    os.chmod(temporary, 0o600)
    # Atomic replacement prevents readers from seeing a partially restored DB.
    os.replace(temporary, destination)
    print("PEGADOS CORE backup validated and restored to:", destination)
finally:
    try:
        temporary.unlink()
    except FileNotFoundError:
        pass
