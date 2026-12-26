#!/usr/bin/env python3
"""Synthèse des rapports bruts produits par quality-analysis.sh (aucune valeur saisie à la main)."""
import csv
import json
import os
import re
import statistics
import sys
import xml.etree.ElementTree as ET
from collections import Counter

OUT = sys.argv[1]
B = os.path.join(OUT, "backend")
F = os.path.join(OUT, "frontend")


def lizard(path):
    rows = []
    with open(path, encoding="utf-8") as f:
        for r in csv.reader(f):
            if len(r) < 12:
                continue
            rows.append(dict(nloc=int(r[0]), ccn=int(r[1]), params=int(r[3]), length=int(r[4]),
                             name=r[7], file=r[6], ns=int(r[11])))
    return rows


def loc(path):
    last = open(path, encoding="utf-8").read().strip().splitlines()[-1]
    return int(last.split()[0])


def ns_tag(tag):
    return tag.split("}")[-1]


def summarize_backend():
    funcs = lizard(os.path.join(B, "lizard.csv"))
    total_loc = loc(os.path.join(B, "loc.txt"))
    worst_cc = max(funcs, key=lambda f: f["ccn"])
    worst_ns = max(funcs, key=lambda f: f["ns"])
    longest = max(funcs, key=lambda f: f["nloc"])
    # CPD : chaque occurrence d'un bloc dupliqué compte (définition proche de SonarQube)
    cpd = ET.parse(os.path.join(B, "cpd.xml")).getroot()
    dups = [d for d in cpd.iter() if ns_tag(d.tag) == "duplication"]
    dup_lines = sum(int(d.get("lines")) * len([f for f in d if ns_tag(f.tag) == "file"]) for d in dups)
    pmd = ET.parse(os.path.join(B, "pmd.xml")).getroot()
    pmd_v = [v for v in pmd.iter() if ns_tag(v.tag) == "violation"]
    pmd_rules = Counter(v.get("rule") for v in pmd_v)
    cs = ET.parse(os.path.join(B, "checkstyle-result.xml")).getroot()
    cs_e = [e for e in cs.iter("error")]
    cs_rules = Counter(e.get("source").split(".")[-1].replace("Check", "") for e in cs_e)
    mm = json.load(open(os.path.join(B, "multimetric.json"), encoding="utf-8"))
    mi = {os.path.basename(k): v["maintainability_index"] for k, v in mm["files"].items()}
    weights = {os.path.basename(k): v["loc"] for k, v in mm["files"].items()}
    jac = ET.parse(os.path.join(B, "jacoco", "jacoco.xml")).getroot()
    cov = {c.get("type"): c for c in jac.findall("counter")}
    pct = lambda c: round(100 * int(c.get("covered")) / (int(c.get("covered")) + int(c.get("missed"))), 1)
    tests = failures = errors = 0
    sdir = os.path.join(B, "surefire")
    for name in os.listdir(sdir):
        root = ET.parse(os.path.join(sdir, name)).getroot()
        tests += int(root.get("tests")); failures += int(root.get("failures")); errors += int(root.get("errors"))
    return {
        "fichiers_java": len(mm["files"]),
        "loc_physiques": total_loc,
        "nloc_lizard": sum(f["nloc"] for f in funcs),
        "methodes": len(funcs),
        "cc_moyenne": round(statistics.mean(f["ccn"] for f in funcs), 2),
        "cc_max": worst_cc["ccn"], "cc_max_methode": worst_cc["name"],
        "methodes_cc_sup_10": sum(f["ccn"] > 10 for f in funcs),
        "imbrication_max": worst_ns["ns"], "imbrication_max_methode": worst_ns["name"],
        "methodes_imbrication_sup_3": sum(f["ns"] > 3 for f in funcs),
        "methode_plus_longue_nloc": longest["nloc"], "methode_plus_longue": longest["name"],
        "methodes_nloc_sup_40": sum(f["nloc"] > 40 for f in funcs),
        "methodes_params_sup_5": sum(f["params"] > 5 for f in funcs),
        "cpd_blocs_dupliques": len(dups), "cpd_lignes_dupliquees": dup_lines,
        "duplication_pourcent": round(100 * dup_lines / total_loc, 2),
        "mi_moyen": round(statistics.mean(mi.values()), 2),
        "mi_pondere_loc": round(sum(mi[k] * weights[k] for k in mi) / sum(weights.values()), 2),
        "mi_min": round(min(mi.values()), 2), "mi_min_fichier": min(mi, key=mi.get),
        "mi_fichiers": {k: round(v, 2) for k, v in sorted(mi.items(), key=lambda kv: kv[1])[:8]},
        "pmd_violations": len(pmd_v), "pmd_par_regle": dict(pmd_rules.most_common()),
        "checkstyle_alertes": len(cs_e), "checkstyle_par_regle": dict(cs_rules.most_common()),
        "tests": tests, "tests_echecs": failures + errors,
        "couverture_lignes": pct(cov["LINE"]), "couverture_branches": pct(cov["BRANCH"]),
    }


def summarize_frontend():
    funcs = lizard(os.path.join(F, "lizard.csv"))
    eslint = json.load(open(os.path.join(F, "eslint.json"), encoding="utf-8"))
    msgs = [m for f in eslint for m in f["messages"]]
    rules = Counter(m.get("ruleId") for m in msgs)
    res = {
        "loc_physiques": loc(os.path.join(F, "loc.txt")),
        "fonctions": len(funcs),
        "cc_moyenne": round(statistics.mean(f["ccn"] for f in funcs), 2),
        "cc_max": max(f["ccn"] for f in funcs),
        "imbrication_max": max(f["ns"] for f in funcs),
        "eslint_erreurs": sum(m["severity"] == 2 for m in msgs),
        "eslint_avertissements": sum(m["severity"] == 1 for m in msgs),
        "eslint_par_regle": dict(rules.most_common()),
    }
    jscpd = os.path.join(F, "jscpd", "jscpd-report.json")
    if os.path.exists(jscpd):
        total = json.load(open(jscpd, encoding="utf-8"))["statistics"]["total"]
        res.update(jscpd_clones=total["clones"], jscpd_lignes_dupliquees=total["duplicatedLines"],
                   duplication_pourcent=round(total["percentage"], 2))
    cov = os.path.join(F, "coverage-summary.json")
    if os.path.exists(cov):
        res["couverture_lignes"] = json.load(open(cov))["total"]["lines"]["pct"]
    log = open(os.path.join(F, "jest.log"), encoding="utf-8", errors="ignore").read()
    m = re.search(r"Tests:\s+(.*)", log)
    res["jest"] = m.group(1).strip() if m else "?"
    return res


summary = {"backend": summarize_backend(), "frontend": summarize_frontend()}
with open(os.path.join(OUT, "summary.json"), "w", encoding="utf-8") as f:
    json.dump(summary, f, ensure_ascii=False, indent=2)
print(json.dumps(summary, ensure_ascii=False, indent=2))
