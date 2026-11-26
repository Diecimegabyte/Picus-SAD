import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import run_persistence_spike as spike


class RunPersistenceSpikeTests(unittest.TestCase):
    def test_parse_args_defaults(self):
        args = spike.parse_args([])
        self.assertEqual(args.psql, "psql")
        self.assertEqual(args.host, "127.0.0.1")
        self.assertEqual(args.port, 5432)
        self.assertEqual(args.admin_user, "postgres")
        self.assertFalse(args.integration_only)

    def test_parse_args_integration_only_and_port(self):
        args = spike.parse_args(["--integration-only", "--port", "5433"])
        self.assertTrue(args.integration_only)
        self.assertEqual(args.port, 5433)

    def test_build_maven_command_full_mode(self):
        cmd = spike.build_maven_command("mvn", integration_only=False)
        self.assertEqual(
            cmd,
            ["mvn", "--batch-mode", "--no-transfer-progress", "-Ppersistence-spike", "clean", "verify"],
        )

    def test_build_maven_command_integration_only_mode(self):
        cmd = spike.build_maven_command("mvn", integration_only=True)
        self.assertEqual(
            cmd,
            [
                "mvn",
                "--batch-mode",
                "--no-transfer-progress",
                "-Ppersistence-spike",
                "-Dtest=none",
                "-Dsurefire.failIfNoSpecifiedTests=false",
                "-Djacoco.skip=true",
                "clean",
                "verify",
            ],
        )


if __name__ == "__main__":
    unittest.main()
