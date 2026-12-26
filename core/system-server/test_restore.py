import os
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("restore.py")


class RestoreTests(unittest.TestCase):
    def run_restore(self, source, destination):
        env = os.environ.copy()
        env["PEGADOS_CORE_RESTORE_SOURCE"] = str(source)
        env["PEGADOS_CORE_RESTORE_DEST"] = str(destination)
        return subprocess.run(
            [sys.executable, str(SCRIPT)],
            env=env,
            capture_output=True,
            text=True,
            timeout=10,
        )

    def test_restore_validates_and_atomically_replaces_destination(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            backup = root / "backup.sqlite3"
            destination = root / "live" / "core.db"
            with sqlite3.connect(backup) as db:
                db.execute("CREATE TABLE sample (value TEXT)")
                db.execute("INSERT INTO sample VALUES ('recovered')")
            destination.parent.mkdir()
            with sqlite3.connect(destination) as db:
                db.execute("CREATE TABLE old_data (value TEXT)")
            result = self.run_restore(backup, destination)
            self.assertEqual(result.returncode, 0, result.stderr)
            with sqlite3.connect(destination) as db:
                self.assertEqual(db.execute("PRAGMA integrity_check").fetchone()[0], "ok")
                self.assertEqual(db.execute("SELECT value FROM sample").fetchone()[0], "recovered")
                self.assertEqual(db.execute(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='old_data'"
                ).fetchone(), None)
            self.assertTrue(backup.is_file())
            self.assertEqual(destination.stat().st_mode & 0o777, 0o600)
            self.assertFalse(list(destination.parent.glob(".pegados-restore-*.tmp")))

    def test_corrupt_backup_does_not_change_existing_destination(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            backup = root / "corrupt.sqlite3"
            destination = root / "core.db"
            backup.write_bytes(b"not a sqlite database")
            with sqlite3.connect(destination) as db:
                db.execute("CREATE TABLE sentinel (value TEXT)")
                db.execute("INSERT INTO sentinel VALUES ('keep')")
            result = self.run_restore(backup, destination)
            self.assertNotEqual(result.returncode, 0)
            with sqlite3.connect(destination) as db:
                self.assertEqual(db.execute("SELECT value FROM sentinel").fetchone()[0], "keep")
            self.assertFalse(list(root.glob(".pegados-restore-*.tmp")))

    def test_missing_explicit_paths_fail(self):
        env = os.environ.copy()
        env.pop("PEGADOS_CORE_RESTORE_SOURCE", None)
        env.pop("PEGADOS_CORE_RESTORE_DEST", None)
        result = subprocess.run(
            [sys.executable, str(SCRIPT)], env=env,
            capture_output=True, text=True, timeout=10,
        )
        self.assertNotEqual(result.returncode, 0)

    def test_restore_supports_source_paths_with_spaces(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            backup = root / "backup with spaces.sqlite3"
            destination = root / "restored core.db"
            with sqlite3.connect(backup) as db:
                db.execute("CREATE TABLE sample (value TEXT)")
                db.execute("INSERT INTO sample VALUES ('space-safe')")
            result = self.run_restore(backup, destination)
            self.assertEqual(result.returncode, 0, result.stderr)
            with sqlite3.connect(destination) as db:
                self.assertEqual(db.execute("SELECT value FROM sample").fetchone()[0], "space-safe")

    def test_source_and_destination_must_differ(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "same.db"
            with sqlite3.connect(path) as db:
                db.execute("CREATE TABLE sample (value TEXT)")
            result = self.run_restore(path, path)
            self.assertNotEqual(result.returncode, 0)
            with sqlite3.connect(path) as db:
                self.assertEqual(db.execute("PRAGMA integrity_check").fetchone()[0], "ok")


if __name__ == "__main__":
    unittest.main()
