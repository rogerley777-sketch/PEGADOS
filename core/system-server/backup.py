#!/usr/bin/env python3
"""Create and verify an atomic SQLite backup for PEGADOS CORE."""
import os
from contextlib import closing
import sqlite3
import tempfile
from datetime import datetime, timezone
from pathlib import Path

source = Path(os.environ.get("PEGADOS_CORE_DB", Path(__file__).with_name("data") / "core.db"))
backup_dir = Path(os.environ.get("PEGADOS_CORE_BACKUP_DIR", Path(__file__).with_name("backups")))
keep = max(1, int(os.environ.get("PEGADOS_CORE_BACKUP_KEEP", "14")))

if not source.is_file():
    raise SystemExit("PEGADOS CORE database does not exist; no backup created.")

backup_dir.mkdir(parents=True, exist_ok=True)
stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%S.%fZ")
destination = backup_dir / ("pegados-core-" + stamp + ".sqlite3")
fd, temporary_name = tempfile.mkstemp(prefix=".pegados-core-", suffix=".tmp", dir=str(backup_dir))
os.close(fd)
temporary = Path(temporary_name)

try:
    # sqlite3 connection context managers commit/rollback but do not close.
    with closing(sqlite3.connect(str(source), timeout=30)) as src:
        with closing(sqlite3.connect(str(temporary), timeout=30)) as dst:
            src.backup(dst)
            result = dst.execute("PRAGMA integrity_check").fetchone()[0]
            if result != "ok":
                raise RuntimeError("SQLite backup integrity check failed.")

    os.chmod(temporary, 0o600)
    # Publish only a fully written and verified backup.
    os.replace(temporary, destination)

    backups = sorted(
        backup_dir.glob("pegados-core-*.sqlite3"),
        key=lambda path: path.name,
        reverse=True,
    )
    for old in backups[keep:]:
        old.unlink()

    print("PEGADOS CORE backup created and verified:", destination.name)
finally:
    try:
        temporary.unlink()
    except FileNotFoundError:
        pass
