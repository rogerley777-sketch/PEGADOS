import os
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("backup.py")


class BackupTests(unittest.TestCase):
    def run_backup(self, source, backup_dir, keep="14"):
        env = os.environ.copy()
        env["PEGADOS_CORE_DB"] = str(source)
        env["PEGADOS_CORE_BACKUP_DIR"] = str(backup_dir)
        env["PEGADOS_CORE_BACKUP_KEEP"] = keep
        return subprocess.run(
            [sys.executable, str(SCRIPT)],
            env=env,
            capture_output=True,
            text=True,
            timeout=10,
        )

    def test_backup_is_created_and_integrity_verified(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "source.db"
            backup_dir = root / "backups"
            with sqlite3.connect(source) as db:
                db.execute("CREATE TABLE sample (value TEXT)")
                db.execute("INSERT INTO sample VALUES ('pegados')")
            result = self.run_backup(source, backup_dir)
            self.assertEqual(result.returncode, 0, result.stderr)
            backups = list(backup_dir.glob("pegados-core-*.sqlite3"))
            self.assertEqual(len(backups), 1)
            with sqlite3.connect(backups[0]) as db:
                self.assertEqual(db.execute("PRAGMA integrity_check").fetchone()[0], "ok")
                self.assertEqual(db.execute("SELECT value FROM sample").fetchone()[0], "pegados")
            self.assertEqual(backups[0].stat().st_mode & 0o777, 0o600)
            self.assertFalse(list(backup_dir.glob("*.tmp")))

    def test_retention_keeps_newest_verified_backups(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "source.db"
            backup_dir = root / "backups"
            with sqlite3.connect(source) as db:
                db.execute("CREATE TABLE sample (value INTEGER)")
                db.execute("INSERT INTO sample VALUES (1)")
            for _ in range(3):
                result = self.run_backup(source, backup_dir, keep="2")
                self.assertEqual(result.returncode, 0, result.stderr)
            backups = list(backup_dir.glob("pegados-core-*.sqlite3"))
            self.assertEqual(len(backups), 2)

    def test_missing_source_fails_without_creating_backup(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            backup_dir = root / "backups"
            result = self.run_backup(root / "missing.db", backup_dir)
            self.assertNotEqual(result.returncode, 0)
            self.assertFalse(backup_dir.exists())


if __name__ == "__main__":
    unittest.main()
