#!/usr/bin/env python3
"""Avvia lo spike con ruolo/database temporanei; la password amministrativa resta in memoria."""
import argparse
from datetime import datetime, timezone
import getpass
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET


def parse_args(argv=None):
    """Analizza gli argomenti CLI mantenendo il default completo per l'uso locale."""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--psql", default="psql")
    parser.add_argument("--host", choices=["127.0.0.1", "localhost"], default="127.0.0.1")
    parser.add_argument("--port", type=int, default=5432)
    parser.add_argument("--admin-user", default="postgres")
    parser.add_argument(
        "--integration-only",
        action="store_true",
        help="Esegue solo i test di integrazione Failsafe (*IT), saltando Surefire e JaCoCo.",
    )
    return parser.parse_args(argv)


def build_maven_command(maven: str, integration_only: bool = False) -> list[str]:
    """Compone il comando Maven per la verifica completa o per i soli test *IT."""
    cmd = [maven, "--batch-mode", "--no-transfer-progress", "-Ppersistence-spike"]
    if integration_only:
        # Build and test (build.yml) copre già Surefire e JaCoCo in parallelo sulle PR.
        cmd.extend(["-Dtest=none", "-Dsurefire.failIfNoSpecifiedTests=false", "-Djacoco.skip=true"])
    cmd.extend(["clean", "verify"])
    return cmd


def main():
    args = parse_args()
    # Risolto prima di creare ruolo e database, così un errore non lascia risorse temporanee.
    maven = shutil.which("mvn")
    if maven is None:
        raise RuntimeError("Maven non trovato nel PATH.")
    root = Path(__file__).resolve().parents[2]
    password = os.environ.get("SPIKE_ADMIN_PASSWORD") or getpass.getpass("Password PostgreSQL locale: ")
    suffix = secrets.token_hex(8)
    database, role = "picus_spike_" + suffix, "picus_probe_" + suffix
    probe_password = secrets.token_hex(24)
    assert re.fullmatch(r"picus_(?:spike|probe)_[a-f0-9]+", database)
    admin_env = dict(os.environ, PGPASSWORD=password, PGCONNECT_TIMEOUT="5")
    # Il processo Maven non eredita le credenziali amministrative.
    test_env = dict(os.environ)
    for key in ["PGPASSWORD", "PGPASSFILE", "SPIKE_ADMIN_PASSWORD"]:
        test_env.pop(key, None)
    test_env.update(SPIKE_DISPOSABLE_DATABASE="true", SPIKE_DB_USER=role, SPIKE_DB_PASSWORD=probe_password,
                    SPIKE_JDBC_URL=f"jdbc:postgresql://{args.host}:{args.port}/{database}")
    psql = [args.psql, "-X", "-v", "ON_ERROR_STOP=1", "-h", args.host, "-p", str(args.port),
            "-U", args.admin_user, "-d", "postgres", "-A", "-t"]

    def execute(sql):
        result = subprocess.run(psql, input=sql + "\n", text=True, capture_output=True, env=admin_env)
        if result.returncode:
            error = result.stderr.replace(password, "[omesso]").replace(probe_password, "[omesso]")
            raise RuntimeError("Operazione sul database di prova fallita: " + error.strip())
        return result.stdout.strip()

    created_role = created_database = False
    exit_code = 1
    try:
        version = execute("select version();")
        print("PostgreSQL raggiungibile. Preparazione di ruolo e database fittizi dedicati.", flush=True)
        execute(f"CREATE ROLE {role} LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '{probe_password}';")
        created_role = True
        execute(f"CREATE DATABASE {database} OWNER {role};")
        created_database = True
        with tempfile.TemporaryDirectory(prefix="picus-persistence-spike-") as tmp:
            logfile = Path(tmp) / "maven.log"
            mode = "integration-only" if args.integration_only else "full"
            maven_cmd = build_maven_command(maven, integration_only=args.integration_only)
            print(f"Verifica ({mode}) con Java/Maven correnti e profilo Maven persistence-spike...", flush=True)
            with logfile.open("w") as log:
                result = subprocess.run(maven_cmd, cwd=root, env=test_env, stdout=log, stderr=subprocess.STDOUT)
            exit_code = result.returncode
            target = root / "target"
            target.mkdir(exist_ok=True)
            text = logfile.read_text(errors="replace").replace(password, "[omesso]").replace(probe_password, "[omesso]")
            (target / "persistence-spike-run.log").write_text(text)
            summaries = []
            for report in sorted((target / "failsafe-reports").glob("TEST-*.xml")):
                tree = ET.parse(report).getroot()
                summaries.append({"suite": tree.get("name"), **{key: int(tree.get(key, "0"))
                    for key in ["tests", "errors", "failures", "skipped"]}})
            commit = subprocess.run(["git", "rev-parse", "HEAD"], cwd=root, capture_output=True, text=True, check=True).stdout.strip()
            evidence = {"recorded_at_utc": datetime.now(timezone.utc).isoformat(), "base_commit": commit,
                        "working_tree": subprocess.run(["git", "status", "--porcelain"], cwd=root, capture_output=True,
                                                       text=True, check=True).stdout.splitlines(),
                        "postgres_version": version, "execution_mode": mode, "exit_code": exit_code,
                        "integration_suites": summaries,
                        "database_evidence": sorted(set(re.findall(r"SPIKE_DATABASE[^\n]+", text))),
                        "credentials": "omesse", "temporary_database_cleanup": "in attesa del teardown"}
            (target / "persistence-spike-summary.json").write_text(json.dumps(evidence, indent=2, ensure_ascii=False) + "\n")
            print(json.dumps({"exit_code": exit_code, "execution_mode": mode, "integration_suites": summaries,
                              "report": "target/persistence-spike-summary.json"}, ensure_ascii=False), flush=True)
            if exit_code:
                print("Ultime righe del log, credenziali omesse:\n" + "\n".join(text.splitlines()[-55:]), flush=True)
    finally:
        if created_database:
            try:
                execute(f"DROP DATABASE {database} WITH (FORCE);")
            except RuntimeError as error:
                print(str(error), file=sys.stderr)
        if created_role:
            try:
                execute(f"DROP ROLE {role};")
            except RuntimeError as error:
                print(str(error), file=sys.stderr)
        summary = root / "target" / "persistence-spike-summary.json"
        if summary.exists():
            evidence = json.loads(summary.read_text())
            evidence["temporary_database_cleanup"] = "completato"
            summary.write_text(json.dumps(evidence, indent=2, ensure_ascii=False) + "\n")
        print("Risorse temporanee rimosse; database preesistenti non modificati.", flush=True)
    return exit_code


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (RuntimeError, OSError) as error:
        print(str(error), file=sys.stderr)
        sys.exit(1)
