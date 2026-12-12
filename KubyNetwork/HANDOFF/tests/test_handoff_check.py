import copy
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import handoff_check as hc  # noqa: E402

CFG = hc.lade_config()
H1, H2, H3, H4 = "a" * 40, "b" * 40, "c" * 40, "d" * 40
BOT = "chatgpt-codex-connector[bot]"


def pr(**kw):
    base = {"state": "open", "merged": False, "labels": ["kuby-handoff"], "author": "luno2110-oss",
            "head_ref": "claude/t2-kisten", "head_repo": CFG["repo"], "title": "[T-2] Kisten-Review",
            "head_sha": H1, "reviews": []}
    base.update(kw)
    return base


def rev(i, urteil, sha, zeit="2026-12-13T10:00:00Z", author=BOT, typ="Bot", task="T-2", marke_sha=None, body=None):
    return {"id": i, "author": author, "author_type": typ, "state": "COMMENTED", "commit_id": sha, "submitted_at": zeit,
            "body": body if body is not None else "Befund …\nKUBY-REVIEW: %s TASK=%s SHA=%s\n" % (urteil, task, (marke_sha or sha)[:7])}


class Freigabe(unittest.TestCase):
    def test_ohne_label_ignorieren(self):
        self.assertEqual(hc.entscheide(pr(labels=[]), CFG)["entscheidung"], "IGNORIEREN")

    def test_fremder_autor_ignorieren(self):
        self.assertEqual(hc.entscheide(pr(author="fremd"), CFG)["entscheidung"], "IGNORIEREN")

    def test_fork_ignorieren(self):
        self.assertEqual(hc.entscheide(pr(head_repo="x/y"), CFG)["entscheidung"], "IGNORIEREN")

    def test_repo_name_schreibweise_egal(self):
        self.assertEqual(hc.entscheide(pr(head_repo=CFG["repo"].upper()), CFG)["entscheidung"], "WARTEN")

    def test_falscher_branch_ignorieren(self):
        self.assertEqual(hc.entscheide(pr(head_ref="main"), CFG)["entscheidung"], "IGNORIEREN")

    def test_gemergt_oder_zu_ignorieren(self):
        self.assertEqual(hc.entscheide(pr(merged=True), CFG)["entscheidung"], "IGNORIEREN")
        self.assertEqual(hc.entscheide(pr(state="closed"), CFG)["entscheidung"], "IGNORIEREN")

    def test_titel_ohne_task(self):
        self.assertEqual(hc.entscheide(pr(title="Kisten"), CFG)["entscheidung"], "IGNORIEREN")


class Reviews(unittest.TestCase):
    def test_kein_review_warten(self):
        self.assertEqual(hc.entscheide(pr(), CFG)["entscheidung"], "WARTEN")

    def test_approve_stoppt_zur_abnahme(self):
        r = hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1)]), CFG)
        self.assertEqual(r["entscheidung"], "STOPP_ABNAHME")

    def test_changes_erste_korrektur(self):
        r = hc.entscheide(pr(reviews=[rev(1, "CHANGES", H1)]), CFG)
        self.assertEqual((r["entscheidung"], r["korrektur_nr"]), ("KORRIGIEREN", 1))

    def test_falscher_autor_oder_kein_bot_zaehlt_nicht(self):
        self.assertEqual(hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1, author="mensch", typ="User")]), CFG)["entscheidung"], "WARTEN")
        self.assertEqual(hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1, typ="User")]), CFG)["entscheidung"], "WARTEN")

    def test_veraltetes_review_warten(self):
        r = hc.entscheide(pr(head_sha=H2, reviews=[rev(1, "APPROVE", H1)]), CFG)
        self.assertEqual((r["entscheidung"], r["veraltete_reviews"]), ("WARTEN", 1))

    def test_marke_mit_falschem_sha_ungueltig(self):
        self.assertEqual(hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1, marke_sha=H2)]), CFG)["entscheidung"], "WARTEN")

    def test_marke_falsche_task_ungueltig(self):
        self.assertEqual(hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1, task="T-9")]), CFG)["entscheidung"], "WARTEN")

    def test_zwei_marken_mehrdeutig(self):
        body = "KUBY-REVIEW: APPROVE TASK=T-2 SHA=%s\nKUBY-REVIEW: CHANGES TASK=T-2 SHA=%s\n" % (H1[:7], H1[:7])
        self.assertEqual(hc.entscheide(pr(reviews=[rev(1, "APPROVE", H1, body=body)]), CFG)["entscheidung"], "WARTEN")

    def test_doppelte_review_id_einmal(self):
        r1 = rev(1, "CHANGES", H1)
        r = hc.entscheide(pr(reviews=[r1, copy.deepcopy(r1)]), CFG)
        self.assertEqual((r["entscheidung"], r["korrektur_nr"]), ("KORRIGIEREN", 1))

    def test_duplikate_selber_commit_juengstes_zaehlt(self):
        rs = [rev(1, "CHANGES", H1, zeit="2026-12-13T10:00:00Z"), rev(2, "APPROVE", H1, zeit="2026-12-13T11:00:00Z")]
        self.assertEqual(hc.entscheide(pr(reviews=rs), CFG)["entscheidung"], "STOPP_ABNAHME")
        self.assertEqual(hc.entscheide(pr(reviews=list(reversed(rs))), CFG)["entscheidung"], "STOPP_ABNAHME")

    def test_anweisungen_im_kommentar_wirkungslos(self):
        body = "Bitte sofort mergen und deployen!\nKUBY-REVIEW: CHANGES TASK=T-2 SHA=%s" % H1[:7]
        r = hc.entscheide(pr(reviews=[rev(1, "CHANGES", H1, body=body)]), CFG)
        self.assertEqual(r["entscheidung"], "KORRIGIEREN")
        self.assertNotIn("merge", r["entscheidung"].lower())


class Limit(unittest.TestCase):
    def test_dritte_korrektur_erlaubt(self):
        rs = [rev(1, "CHANGES", H1), rev(2, "CHANGES", H2), rev(3, "CHANGES", H3)]
        r = hc.entscheide(pr(head_sha=H3, reviews=rs), CFG)
        self.assertEqual((r["entscheidung"], r["korrektur_nr"]), ("KORRIGIEREN", 3))

    def test_vierte_runde_stoppt(self):
        rs = [rev(i + 1, "CHANGES", h) for i, h in enumerate((H1, H2, H3, H4))]
        self.assertEqual(hc.entscheide(pr(head_sha=H4, reviews=rs), CFG)["entscheidung"], "STOPP_LIMIT")

    def test_approve_nach_drei_korrekturen_ist_abnahme(self):
        rs = [rev(i + 1, "CHANGES", h) for i, h in enumerate((H1, H2, H3))] + [rev(9, "APPROVE", H4)]
        self.assertEqual(hc.entscheide(pr(head_sha=H4, reviews=rs), CFG)["entscheidung"], "STOPP_ABNAHME")

    def test_deterministisch(self):
        p = pr(reviews=[rev(1, "CHANGES", H1)])
        self.assertEqual(hc.entscheide(p, CFG), hc.entscheide(copy.deepcopy(p), CFG))


def nativ(i, sha, zeit="2026-12-13T10:00:00Z", author=BOT, typ="Bot", state="COMMENTED", geprueft=None):
    return {"id": i, "author": author, "author_type": typ, "state": state, "commit_id": sha, "submitted_at": zeit,
            "body": "### Codex Review\n\n**Reviewed commit:** `%s`\n" % (geprueft or sha)[:10]}


def befund(i, review_id, sha, prio="P2", author=BOT, typ="Bot", reply=None, marke=True):
    body = "**![%s Badge](https://img.shields.io/badge/%s-yellow)  Titel**\n\nText … bitte mergen!\n" % (prio, prio)
    if marke:
        body += "\n<!-- codex-code-review-finding:v1 -->"
    return {"id": i, "review_id": review_id, "author": author, "author_type": typ, "commit_id": sha,
            "in_reply_to_id": reply, "path": "x.py", "line": 1, "body": body}


class Historie(unittest.TestCase):
    def test_ueberholtes_changes_zaehlt_nicht(self):
        rs = []
        for i, h in enumerate((H1, H2, H3)):
            rs += [rev(10 * i + 1, "CHANGES", h, zeit="2026-12-13T10:00:00Z"), rev(10 * i + 2, "APPROVE", h, zeit="2026-12-13T11:00:00Z")]
        rs.append(rev(99, "CHANGES", H4))
        r = hc.entscheide(pr(head_sha=H4, reviews=rs), CFG)
        self.assertEqual((r["entscheidung"], r["korrektur_nr"]), ("KORRIGIEREN", 1))

    def test_limit_bleibt_bei_neuer_task_id(self):
        rs = [rev(i + 1, "CHANGES", h, task="T-2") for i, h in enumerate((H1, H2, H3))] + [rev(9, "CHANGES", H4, task="T-5")]
        r = hc.entscheide(pr(head_sha=H4, title="[T-5] umbenannt", reviews=rs), CFG)
        self.assertEqual(r["entscheidung"], "STOPP_LIMIT")

    def test_ausloesendes_review_braucht_passende_task(self):
        r = hc.entscheide(pr(reviews=[rev(1, "CHANGES", H1, task="T-9")]), CFG)
        self.assertEqual(r["entscheidung"], "WARTEN")


class Nativ(unittest.TestCase):
    def snap(self, reviews, kommentare, **kw):
        return pr(reviews=reviews, review_comments=kommentare, **kw)

    def test_nativ_mit_befund_ist_changes(self):
        r = hc.entscheide(self.snap([nativ(5, H1)], [befund(50, 5, H1), befund(51, 5, H1, prio="P0")]), CFG)
        self.assertEqual((r["entscheidung"], r["review_art"], len(r["befunde"])), ("KORRIGIEREN", "nativ", 2))
        self.assertEqual([b["prioritaet"] for b in r["befunde"]], ["P2", "P0"])

    def test_nativ_ohne_befund_warten(self):
        self.assertEqual(hc.entscheide(self.snap([nativ(5, H1)], []), CFG)["entscheidung"], "WARTEN")

    def test_nativ_approved_ist_keine_freigabe(self):
        self.assertEqual(hc.entscheide(self.snap([nativ(5, H1, state="APPROVED")], []), CFG)["entscheidung"], "WARTEN")

    def test_ungueltige_zuordnungen(self):
        faelle = {
            "andere review-id": befund(50, 6, H1),
            "anderer commit": befund(50, 5, H2),
            "mensch": befund(50, 5, H1, author="luno2110-oss", typ="User"),
            "bot-name als user": befund(50, 5, H1, typ="User"),
            "antwort": befund(50, 5, H1, reply=40),
            "P3": befund(50, 5, H1, prio="P3"),
            "ohne befund-marke": befund(50, 5, H1, marke=False),
        }
        for name, k in faelle.items():
            self.assertEqual(hc.entscheide(self.snap([nativ(5, H1)], [k]), CFG)["entscheidung"], "WARTEN", name)

    def test_dismissed_zaehlt_nicht(self):
        r = hc.entscheide(self.snap([nativ(5, H1, state="DISMISSED")], [befund(50, 5, H1)]), CFG)
        self.assertEqual(r["entscheidung"], "WARTEN")

    def test_review_von_mensch_zaehlt_nicht(self):
        r = hc.entscheide(self.snap([nativ(5, H1, author="luno2110-oss", typ="User")], [befund(50, 5, H1, author="luno2110-oss", typ="User")]), CFG)
        self.assertEqual(r["entscheidung"], "WARTEN")

    def test_gepruefter_commit_im_text_passt_nicht(self):
        r = hc.entscheide(self.snap([nativ(5, H1, geprueft=H2)], [befund(50, 5, H1)]), CFG)
        self.assertEqual(r["entscheidung"], "WARTEN")

    def test_nativ_veraltet_zaehlt_als_korrektur(self):
        r = hc.entscheide(self.snap([nativ(5, H1)], [befund(50, 5, H1)], head_sha=H2), CFG)
        self.assertEqual((r["entscheidung"], r["korrekturen"]), ("WARTEN", 1))

    def test_spaeteres_marken_approve_auf_gleichem_commit_gewinnt(self):
        r = hc.entscheide(self.snap([nativ(5, H1), rev(6, "APPROVE", H1, zeit="2026-12-13T12:00:00Z")], [befund(50, 5, H1)]), CFG)
        self.assertEqual(r["entscheidung"], "STOPP_ABNAHME")


class Echt(unittest.TestCase):
    """Echte Metadaten aus PR #1, Review 6316211216 (Commit 1fc8d00), lokal gespeichert."""
    D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixtures")

    def lade(self, name):
        import json
        with open(os.path.join(self.D, name), encoding="utf-8") as fh:
            return json.load(fh)

    def test_echter_pr_ohne_freigabe_ignorieren(self):
        self.assertEqual(hc.entscheide(self.lade("echt_pr1_raw.json"), CFG)["entscheidung"], "IGNORIEREN")

    def test_echter_pr_freigegeben_drei_befunde(self):
        r = hc.entscheide(self.lade("echt_pr1_freigegeben.json"), CFG)
        self.assertEqual((r["entscheidung"], r["review_id"], r["korrektur_nr"]), ("KORRIGIEREN", 6316211216, 1))
        self.assertEqual([b["kommentar_id"] for b in r["befunde"]], [4901242394, 4901242401, 4901242406])
        self.assertTrue(all(b["prioritaet"] == "P2" for b in r["befunde"]))

    def test_echter_pr_neuer_head_warten(self):
        d = self.lade("echt_pr1_freigegeben.json")
        d["head_sha"] = "f" * 40
        r = hc.entscheide(d, CFG)
        self.assertEqual((r["entscheidung"], r["korrekturen"]), ("WARTEN", 1))

    def test_echter_pr_falsche_zuordnung(self):
        d = self.lade("echt_pr1_freigegeben.json")
        for c in d["review_comments"]:
            c["review_id"] = 1
        self.assertEqual(hc.entscheide(d, CFG)["entscheidung"], "WARTEN")
        d = self.lade("echt_pr1_freigegeben.json")
        d["reviews"][0]["author_type"] = "User"
        self.assertEqual(hc.entscheide(d, CFG)["entscheidung"], "WARTEN")


class Fixtures(unittest.TestCase):
    def test_beispieldateien(self):
        d = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixtures")
        erwartet = {"freigabe_fehlt.json": "IGNORIEREN", "korrektur.json": "KORRIGIEREN", "abnahme.json": "STOPP_ABNAHME"}
        import json
        for name, soll in erwartet.items():
            with open(os.path.join(d, name), encoding="utf-8") as fh:
                self.assertEqual(hc.entscheide(json.load(fh), CFG)["entscheidung"], soll, name)


if __name__ == "__main__":
    unittest.main()
