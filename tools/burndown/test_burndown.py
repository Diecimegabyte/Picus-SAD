"""Test delle funzioni pure di burndown.py (solo stdlib).

Esecuzione, dalla cartella tools/burndown:  python -m unittest
"""

import datetime as dt
import unittest

import burndown as b

D = dt.date


def iterations():
    return [
        {"title": "Iteration 1", "start": D(2026, 10, 23), "duration": 14},
        {"title": "Iteration 2", "start": D(2026, 11, 6), "duration": 14},
        {"title": "Iteration 3", "start": D(2026, 11, 20), "duration": 14},
    ]


def node(number, iteration="Iteration 2", estimate=None, closed=None,
         labels=("type: user-story",), typename="Issue", status="Todo"):
    content = {"__typename": typename}
    if typename == "Issue":
        content.update({
            "number": number, "title": f"Issue {number}",
            "state": "CLOSED" if closed else "OPEN", "closedAt": closed,
            "labels": {"nodes": [{"name": n} for n in labels]},
        })
    return {
        "content": content,
        "iteration": {"title": iteration} if iteration else None,
        "estimate": {"number": estimate} if estimate is not None else None,
        "status": {"name": status},
    }


def issues_of(nodes, title="Iteration 2"):
    return b.select_issues(b.normalize_items(nodes), title)


class ChooseIteration(unittest.TestCase):
    def test_contains_today(self):
        self.assertEqual(b.choose_iteration(iterations(), D(2026, 11, 11))["title"], "Iteration 2")

    def test_first_and_last_day(self):
        self.assertEqual(b.choose_iteration(iterations(), D(2026, 11, 6))["title"], "Iteration 2")
        self.assertEqual(b.choose_iteration(iterations(), D(2026, 11, 19))["title"], "Iteration 2")
        self.assertEqual(b.choose_iteration(iterations(), D(2026, 11, 20))["title"], "Iteration 3")

    def test_gap_uses_last_started(self):
        its = [iterations()[0], iterations()[2]]
        self.assertEqual(b.choose_iteration(its, D(2026, 11, 15))["title"], "Iteration 1")

    def test_after_all_uses_last(self):
        self.assertEqual(b.choose_iteration(iterations(), D(2027, 3, 1))["title"], "Iteration 3")

    def test_explicit_title(self):
        self.assertEqual(b.choose_iteration(iterations(), D(2026, 11, 11), "iteration 3")["title"], "Iteration 3")

    def test_unknown_title(self):
        with self.assertRaises(ValueError):
            b.choose_iteration(iterations(), D(2026, 11, 11), "Iteration 9")

    def test_number(self):
        self.assertEqual(b.iteration_number("Iteration 2"), 2)
        self.assertEqual(b.iteration_number("Sprint", 7), 7)

    def test_parse_orders_completed_first(self):
        cfg = {"iterations": [{"title": "Iteration 2", "startDate": "2026-11-06", "duration": 14}],
               "completedIterations": [{"title": "Iteration 1", "startDate": "2026-10-23", "duration": 14}]}
        self.assertEqual([i["title"] for i in b.parse_iterations(cfg)], ["Iteration 1", "Iteration 2"])


class Points(unittest.TestCase):
    def test_fallback(self):
        self.assertEqual(b.issue_points({"estimate": None}), 1)
        self.assertEqual(b.issue_points({"estimate": 0}), 1)

    def test_estimate(self):
        self.assertEqual(b.issue_points({"estimate": 5}), 5)
        self.assertEqual(b.issue_points({"estimate": 0.5}), 0.5)


class Filtering(unittest.TestCase):
    def test_excludes_pr_epic_other_iteration(self):
        nodes = [
            node(1), node(2, typename="PullRequest"),
            node(3, labels=("type: epic",)), node(4, iteration="Iteration 3"),
            node(5, iteration=None), {"content": None, "iteration": None},
        ]
        self.assertEqual([i["number"] for i in issues_of(nodes)], [1])


class Series(unittest.TestCase):
    def series(self, nodes, today):
        return b.compute_series(issues_of(nodes), D(2026, 11, 6), 14, today)

    def test_flat_without_closures(self):
        rows = self.series([node(n) for n in range(1, 25)], D(2026, 11, 11))
        actual = [r["remaining"] for r in rows if r["remaining"] is not None]
        self.assertEqual(actual, [24] * 6)
        self.assertIsNone(rows[6]["remaining"])

    def test_ideal_linear(self):
        rows = self.series([node(n, estimate=13) for n in range(1, 3)], D(2026, 11, 6))
        self.assertEqual(rows[0]["ideal"], 26)
        self.assertEqual(rows[-1]["ideal"], 0)
        self.assertAlmostEqual(rows[1]["ideal"], 26 * 12 / 13, places=2)

    def test_closure_drops_on_right_day(self):
        nodes = [node(1, estimate=3, closed="2026-11-09T10:00:00Z"), node(2), node(3, estimate=2)]
        rows = self.series(nodes, D(2026, 11, 11))
        self.assertEqual([r["remaining"] for r in rows[:6]], [6, 6, 6, 3, 3, 3])

    def test_midnight_boundary_rome(self):
        # 23:30 UTC del 9/11 sono le 00:30 del 10/11 a Roma (CET)
        nodes = [node(1, closed="2026-11-09T23:30:00Z"), node(2)]
        rows = self.series(nodes, D(2026, 11, 11))
        self.assertEqual([r["remaining"] for r in rows[:6]], [2, 2, 2, 2, 1, 1])
        # 22:30 UTC del 9/11 sono le 23:30 del 9/11 a Roma
        nodes = [node(1, closed="2026-11-09T22:30:00Z"), node(2)]
        rows = self.series(nodes, D(2026, 11, 11))
        self.assertEqual([r["remaining"] for r in rows[:6]], [2, 2, 2, 1, 1, 1])

    def test_summer_offset(self):
        self.assertEqual(b.local_date("2026-07-14T22:30:00Z"), D(2026, 7, 15))
        self.assertEqual(b.local_date("2026-07-14T21:30:00Z"), D(2026, 7, 14))

    def test_fallback_offset_matches_rules(self):
        utc = dt.timezone.utc
        self.assertEqual(b._rome_offset_fallback(dt.datetime(2026, 7, 1, tzinfo=utc)), 2)
        self.assertEqual(b._rome_offset_fallback(dt.datetime(2026, 11, 9, tzinfo=utc)), 1)
        self.assertEqual(b._rome_offset_fallback(dt.datetime(2026, 3, 29, 0, 59, tzinfo=utc)), 1)
        self.assertEqual(b._rome_offset_fallback(dt.datetime(2026, 3, 29, 1, 0, tzinfo=utc)), 2)

    def test_closed_before_start_counts_from_day_zero(self):
        rows = self.series([node(1, closed="2026-11-01T09:00:00Z"), node(2)], D(2026, 11, 7))
        self.assertEqual(rows[0]["remaining"], 1)

    def test_all_closed_reaches_zero(self):
        rows = self.series([node(1, closed="2026-11-08T09:00:00Z")], D(2026, 11, 10))
        self.assertEqual([r["remaining"] for r in rows[:5]], [1, 1, 0, 0, 0])

    def test_today_before_start(self):
        rows = self.series([node(1)], D(2026, 11, 1))
        self.assertTrue(all(r["remaining"] is None for r in rows))

    def test_empty_iteration(self):
        rows = self.series([], D(2026, 11, 11))
        self.assertEqual(len(rows), 14)
        self.assertEqual([r["remaining"] for r in rows[:6]], [0] * 6)
        self.assertTrue(all(r["ideal"] == 0 for r in rows))

    def test_context_empty_iteration(self):
        ctx = b.build_context(iterations(), [], D(2026, 11, 11), "current")
        self.assertEqual((ctx["n"], ctx["total"], ctx["unestimated"]), (2, 0, 0))


if __name__ == "__main__":
    unittest.main()
