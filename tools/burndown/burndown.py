#!/usr/bin/env python3
"""Burndown di un'iteration della board GitHub Project, in story point.

Legge la board con `gh api graphql`, calcola il lavoro rimasto giorno per
giorno e scrive grafico (PNG), tabella (Markdown) e dati (CSV).

Unita': campo `Estimate` della board; le issue senza stima (o con stima
nulla) contano 1 punto. Pull request ed Epic (label `type: epic`) sono escluse.

Limite: lo scope e' quello attuale della board. Le issue aggiunte o tolte
dall'iteration a sprint iniziato non sono ricostruite storicamente.
"""

import argparse
import csv
import datetime as dt
import json
import re
import subprocess
import sys
from pathlib import Path

DEFAULT_ORG = "SAD-2026-UNINA-Projects"
DEFAULT_PROJECT = 13
EPIC_LABEL = "type: epic"
FALLBACK_POINTS = 1
TZ_NAME = "Europe/Rome"

QUERY = """
query($org: String!, $num: Int!, $cursor: String) {
  organization(login: $org) {
    projectV2(number: $num) {
      field(name: "Iteration") {
        ... on ProjectV2IterationField {
          configuration {
            iterations { title startDate duration }
            completedIterations { title startDate duration }
          }
        }
      }
      items(first: 100, after: $cursor) {
        pageInfo { hasNextPage endCursor }
        nodes {
          content {
            __typename
            ... on Issue {
              number title state closedAt
              labels(first: 30) { nodes { name } }
            }
          }
          iteration: fieldValueByName(name: "Iteration") {
            ... on ProjectV2ItemFieldIterationValue { title }
          }
          estimate: fieldValueByName(name: "Estimate") {
            ... on ProjectV2ItemFieldNumberValue { number }
          }
          status: fieldValueByName(name: "Status") {
            ... on ProjectV2ItemFieldSingleSelectValue { name }
          }
        }
      }
    }
  }
}
"""


# ---------------------------------------------------------------- fuso orario

def _last_sunday(year, month):
    d = dt.date(year, month, 31)
    return d - dt.timedelta(days=(d.weekday() + 1) % 7)


def _rome_offset_fallback(moment_utc):
    """Offset di Europe/Rome (ore) con le regole UE, se tzdata manca."""
    y = moment_utc.year
    start = dt.datetime.combine(_last_sunday(y, 3), dt.time(1), dt.timezone.utc)
    end = dt.datetime.combine(_last_sunday(y, 10), dt.time(1), dt.timezone.utc)
    return 2 if start <= moment_utc < end else 1


def local_date(iso_utc):
    """Data (fuso Europe/Rome) di un timestamp ISO 8601, es. 2026-11-10T23:30:00Z."""
    moment = dt.datetime.fromisoformat(iso_utc.replace("Z", "+00:00"))
    if moment.tzinfo is None:
        moment = moment.replace(tzinfo=dt.timezone.utc)
    moment = moment.astimezone(dt.timezone.utc)
    try:
        from zoneinfo import ZoneInfo
        return moment.astimezone(ZoneInfo(TZ_NAME)).date()
    except Exception:
        shifted = moment + dt.timedelta(hours=_rome_offset_fallback(moment))
        return shifted.date()


def today_local():
    return local_date(dt.datetime.now(dt.timezone.utc).isoformat())


# ------------------------------------------------------- logica di calcolo

def parse_iterations(config):
    """Elenco ordinato di iteration {title, start, duration} dalla configurazione."""
    raw = list((config or {}).get("completedIterations") or [])
    raw += list((config or {}).get("iterations") or [])
    result = [
        {
            "title": it["title"],
            "start": dt.date.fromisoformat(it["startDate"]),
            "duration": int(it["duration"]),
        }
        for it in raw
    ]
    result.sort(key=lambda it: it["start"])
    return result


def iteration_number(title, fallback=None):
    """Numero N di 'Iteration N'; se manca, il valore di ripiego."""
    m = re.search(r"(\d+)\s*$", title) or re.search(r"(\d+)", title)
    return int(m.group(1)) if m else fallback


def choose_iteration(iterations, today, selector="current"):
    """Sceglie l'iteration.

    'current': quella il cui intervallo contiene `today`; se nessuna, l'ultima
    gia' iniziata; se nessuna e' iniziata, la prima. Altrimenti un titolo esatto
    (senza distinguere maiuscole).
    """
    if not iterations:
        raise ValueError("La board non ha iteration.")
    if selector and selector != "current":
        for it in iterations:
            if it["title"].strip().lower() == selector.strip().lower():
                return it
        names = ", ".join(it["title"] for it in iterations)
        raise ValueError(f"Iteration '{selector}' non trovata. Disponibili: {names}.")
    for it in iterations:
        if it["start"] <= today < it["start"] + dt.timedelta(days=it["duration"]):
            return it
    started = [it for it in iterations if it["start"] <= today]
    return started[-1] if started else iterations[0]


def normalize_items(nodes):
    """Trasforma i nodi GraphQL in issue; scarta PR, card senza contenuto e Epic."""
    issues = []
    for node in nodes:
        content = node.get("content") or {}
        if content.get("__typename") != "Issue":
            continue
        labels = [l["name"] for l in (content.get("labels") or {}).get("nodes", [])]
        if EPIC_LABEL in labels:
            continue
        iteration = node.get("iteration") or {}
        estimate = node.get("estimate") or {}
        status = node.get("status") or {}
        issues.append({
            "number": content["number"],
            "title": content["title"],
            "state": content.get("state"),
            "closed_at": content.get("closedAt"),
            "labels": labels,
            "estimate": estimate.get("number"),
            "iteration": iteration.get("title"),
            "status": status.get("name"),
        })
    return issues


def select_issues(issues, iteration_title):
    picked = [i for i in issues if i["iteration"] == iteration_title]
    return sorted(picked, key=lambda i: i["number"])


def issue_points(issue):
    est = issue.get("estimate")
    return est if est is not None and est > 0 else FALLBACK_POINTS


def is_estimated(issue):
    est = issue.get("estimate")
    return est is not None and est > 0


def closed_day(issue):
    return local_date(issue["closed_at"]) if issue.get("closed_at") else None


def compute_series(issues, start, duration, today):
    """Una riga per giorno: data, rimanente reale (None dopo oggi), ideale.

    Il rimanente di un giorno e' il lavoro non ancora chiuso a fine giornata.
    L'ideale scende linearmente dal totale (primo giorno) a 0 (ultimo giorno).
    """
    total = sum(issue_points(i) for i in issues)
    closures = [(closed_day(i), issue_points(i)) for i in issues if i.get("closed_at")]
    rows = []
    for n in range(duration):
        day = start + dt.timedelta(days=n)
        ideal = total * (duration - 1 - n) / (duration - 1) if duration > 1 else 0.0
        actual = None
        if day <= today:
            actual = total - sum(p for d, p in closures if d <= day)
        rows.append({"date": day, "remaining": actual, "ideal": round(ideal, 2)})
    return rows


def fmt_num(x):
    return str(int(x)) if float(x).is_integer() else f"{x:.2f}".rstrip("0").rstrip(".")


# --------------------------------------------------------------------- I/O

class BoardError(RuntimeError):
    pass


def gh_graphql(org, number, cursor=None):
    cmd = ["gh", "api", "graphql", "-f", f"query={QUERY}", "-f", f"org={org}",
           "-F", f"num={number}"]
    if cursor:
        cmd += ["-f", f"cursor={cursor}"]
    try:
        proc = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8")
    except FileNotFoundError:
        raise BoardError("Comando 'gh' non trovato: installa GitHub CLI "
                         "(https://cli.github.com) e autenticati con 'gh auth login'.")
    if proc.returncode != 0:
        err = (proc.stderr or proc.stdout or "").strip()
        hint = ""
        if any(k in err.lower() for k in ("scope", "resource not accessible",
                                           "could not resolve", "bad credentials",
                                           "authentication", "401", "403")):
            hint = (" Verifica che il token abbia gli scope 'read:project' e 'repo' "
                    "(in locale: 'gh auth refresh -s project').")
        raise BoardError(f"Lettura della board non riuscita: {err}{hint}")
    try:
        data = json.loads(proc.stdout)
    except json.JSONDecodeError:
        raise BoardError("Risposta di GitHub non valida (JSON atteso).")
    if data.get("errors"):
        msgs = "; ".join(e.get("message", "?") for e in data["errors"])
        raise BoardError(f"Errore GraphQL: {msgs}. Verifica gli scope 'read:project' e 'repo' del token.")
    project = ((data.get("data") or {}).get("organization") or {}).get("projectV2")
    if not project:
        raise BoardError(f"Project {number} dell'organizzazione {org} non trovato o non accessibile.")
    return project


def fetch_board(org, number):
    """Restituisce (iterations, nodes) con tutte le pagine di item."""
    nodes, cursor, iterations = [], None, None
    while True:
        project = gh_graphql(org, number, cursor)
        if iterations is None:
            field = project.get("field") or {}
            iterations = parse_iterations(field.get("configuration"))
        page = project["items"]
        nodes.extend(page["nodes"])
        if not page["pageInfo"]["hasNextPage"]:
            return iterations, nodes
        cursor = page["pageInfo"]["endCursor"]


# ------------------------------------------------------------------ output

MONTHS = ["gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio",
          "agosto", "settembre", "ottobre", "novembre", "dicembre"]


def it_date(d, year=True):
    return f"{d.day} {MONTHS[d.month - 1]}" + (f" {d.year}" if year else "")


def short(d):
    return d.strftime("%d/%m")


def write_csv(path, rows):
    with open(path, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["data", "rimanente", "ideale"])
        for r in rows:
            w.writerow([r["date"].isoformat(),
                        "" if r["remaining"] is None else fmt_num(r["remaining"]),
                        fmt_num(r["ideal"])])


def write_markdown(path, ctx):
    n, rows, issues = ctx["n"], ctx["rows"], ctx["issues"]
    if ctx["remaining_today"] is None:
        rimasto = "* Lo Sprint non è ancora iniziato: nessun dato reale."
    else:
        rimasto = f"* Lavoro rimasto a oggi: **{fmt_num(ctx['remaining_today'])} punti**."
    lines = [
        f"# Burndown Sprint S{n}",
        "",
        f"> {ctx['title']} · dal {it_date(ctx['start'])} al {it_date(ctx['end'])} · "
        f"generato il {it_date(ctx['today'])} · unità: story point",
        "",
        f"![Burndown Sprint S{n}](burndown-S{n}.png)",
        "",
        "## Riepilogo",
        "",
        f"* Totale: **{fmt_num(ctx['total'])} punti** su {len(issues)} issue.",
        f"* Issue senza stima (contate {FALLBACK_POINTS} punto): {ctx['unestimated']}.",
        rimasto,
        "",
        "## Lavoro rimasto per giorno",
        "",
        "| Data | Rimanente | Ideale |",
        "| --- | --- | --- |",
    ]
    for r in rows:
        rem = "-" if r["remaining"] is None else fmt_num(r["remaining"])
        lines.append(f"| {short(r['date'])} | {rem} | {fmt_num(r['ideal'])} |")
    lines += ["", "## Issue dello Sprint", "",
              "| Issue | Titolo | Punti | Stato | Chiusa il |",
              "| --- | --- | --- | --- | --- |"]
    for i in issues:
        pts = fmt_num(issue_points(i)) + ("" if is_estimated(i) else " (senza stima)")
        cd = closed_day(i)
        title = i["title"].replace("|", "\\|")
        lines.append(f"| #{i['number']} | {title} | {pts} | {i['status'] or '-'} | "
                     f"{short(cd) if cd else '-'} |")
    lines += [
        "", "## Note e limiti", "",
        f"* Le issue senza stima nel campo `Estimate` della board contano {FALLBACK_POINTS} punto.",
        "* Sono escluse pull request ed Epic (label `type: epic`).",
        "* Lo scope è quello attuale della board: le issue aggiunte o tolte dall'iteration "
        "a Sprint iniziato non sono ricostruite storicamente.",
        "* Una issue è considerata completata nel giorno (fuso Europe/Rome) della sua chiusura su GitHub.",
        "* La linea ideale scende linearmente dal totale a 0 tra il primo e l'ultimo giorno dello Sprint.",
        "",
    ]
    Path(path).write_text("\n".join(lines), encoding="utf-8")


def write_png(path, ctx):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.dates as mdates
    import matplotlib.pyplot as plt

    rows = ctx["rows"]
    days = [r["date"] for r in rows]
    ideal = [r["ideal"] for r in rows]
    real = [(r["date"], r["remaining"]) for r in rows if r["remaining"] is not None]

    fig, ax = plt.subplots(figsize=(10, 6), dpi=130)
    ax.plot(days, ideal, linestyle="--", color="#6b7280", linewidth=2, label="Linea ideale")
    if real:
        ax.step([d for d, _ in real], [v for _, v in real], where="post",
                color="#1d4ed8", linewidth=2.5, label="Lavoro rimasto")
        ax.plot([d for d, _ in real], [v for _, v in real], "o", color="#1d4ed8", markersize=4)
    ax.set_title(f"Burndown Sprint S{ctx['n']} ({ctx['title']}), "
                 f"{short(ctx['start'])} - {short(ctx['end'])}", fontsize=13, pad=12)
    ax.set_xlabel("Giorno")
    ax.set_ylabel("Story point rimasti")
    ax.set_ylim(0, max(ctx["total"], 1) * 1.1)
    ax.set_xlim(days[0], days[-1])
    ax.xaxis.set_major_locator(mdates.DayLocator(interval=1 if len(days) <= 16 else 2))
    ax.xaxis.set_major_formatter(mdates.DateFormatter("%d/%m"))
    plt.setp(ax.get_xticklabels(), rotation=45, ha="right")
    ax.grid(True, alpha=0.3)
    ax.legend(loc="upper right")
    note = (f"Generato il {it_date(ctx['today'])}. Unità: story point (campo Estimate); "
            f"{ctx['unestimated']} issue su {len(ctx['issues'])} senza stima contate "
            f"{FALLBACK_POINTS} punto.\nScope = quello attuale della board "
            "(non ricostruisce le modifiche a Sprint iniziato).")
    fig.text(0.01, 0.01, note, fontsize=8, color="#374151", ha="left", va="bottom")
    fig.tight_layout(rect=(0, 0.07, 1, 1))
    fig.savefig(path)
    plt.close(fig)


# -------------------------------------------------------------------- main

def build_context(iterations, nodes, today, selector):
    it = choose_iteration(iterations, today, selector)
    n = iteration_number(it["title"], iterations.index(it) + 1)
    issues = select_issues(normalize_items(nodes), it["title"])
    rows = compute_series(issues, it["start"], it["duration"], today)
    total = sum(issue_points(i) for i in issues)
    actual = [r["remaining"] for r in rows if r["remaining"] is not None]
    return {
        "n": n, "title": it["title"], "start": it["start"],
        "end": it["start"] + dt.timedelta(days=it["duration"] - 1),
        "today": today, "issues": issues, "rows": rows, "total": total,
        "unestimated": sum(1 for i in issues if not is_estimated(i)),
        "remaining_today": actual[-1] if actual else None,
    }


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    p.add_argument("--org", default=DEFAULT_ORG)
    p.add_argument("--project", type=int, default=DEFAULT_PROJECT)
    p.add_argument("--iteration", default="current",
                   help="'current' (default) oppure un titolo, es. \"Iteration 2\"")
    p.add_argument("--out", default="burndown-out", help="cartella di output")
    p.add_argument("--today", help="data odierna YYYY-MM-DD (per test)")
    args = p.parse_args(argv)

    try:
        today = dt.date.fromisoformat(args.today) if args.today else today_local()
        iterations, nodes = fetch_board(args.org, args.project)
        ctx = build_context(iterations, nodes, today, args.iteration.strip() or "current")
    except (BoardError, ValueError) as e:
        print(f"Errore: {e}", file=sys.stderr)
        return 1

    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    n = ctx["n"]
    write_csv(out / f"burndown-S{n}.csv", ctx["rows"])
    write_markdown(out / f"burndown-S{n}.md", ctx)
    write_png(out / f"burndown-S{n}.png", ctx)

    print(f"{ctx['title']} (S{n}): {short(ctx['start'])}-{short(ctx['end'])}, "
          f"{len(ctx['issues'])} issue, totale {fmt_num(ctx['total'])} punti, "
          f"{ctx['unestimated']} senza stima.")
    for r in ctx["rows"]:
        if r["remaining"] is not None:
            print(f"  {short(r['date'])}: rimanente {fmt_num(r['remaining'])}, "
                  f"ideale {fmt_num(r['ideal'])}")
    print(f"Output in {out.resolve()}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
