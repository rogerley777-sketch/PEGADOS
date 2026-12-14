#!/usr/bin/env python3
"""Create a consistent SQLite backup for PEGADOS CORE."""
import os
import sqlite3
from datetime import datetime, timezone
from pathlib import Path

source = Path(os.environ.get("PEGADOS_CORE_DB", Path(__file__).with_name("data") / "core.db"))
backup_dir = Path(os.environ.get("PEGADOS_CORE_BACKUP_DIR", Path(__file__).with_name("backups")))
keep = max(1, int(os.environ.get("PEGADOS_CORE_BACKUP_KEEP", "14")))

if not source.is_file():
    raise SystemExit("PEGADOS CORE database does not exist; no backup created.")

backup_dir.mkdir(parents=True, exist_ok=True)
stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
destination = backup_dir / ("pegados-core-" + stamp + ".sqlite3")

with sqlite3.connect(str(source), timeout=30) as src:
    with sqlite3.connect(str(destination)) as dst:
        src.backup(dst)

os.chmod(destination, 0o600)
backups = sorted(backup_dir.glob("pegados-core-*.sqlite3"), key=lambda p: p.name, reverse=True)
for old in backups[keep:]:
    old.unlink()

print("PEGADOS CORE backup created:", destination.name)
