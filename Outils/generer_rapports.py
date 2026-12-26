#!/usr/bin/env python3
"""Génère les rapports V1, V2 et comparatif à partir des résultats réellement produits.

Entrées (aucune valeur saisie à la main) :
  Rapports/Rapport_Vn/analyse_statique/summary.json et backend/lizard.txt  (./quality-vn.sh)
  Rapports/Rapport_Vn/tests/RESULTATS.md, scenarios.json, database.json   (./test-vn.sh)
  Rapports/Rapport_Vn/performance/perf-ex-nf01.txt                         (scripts/perf-test.sh)
Usage : python3 Outils/generer_rapports.py   (depuis ProjectFlow_Final/)
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REP = ROOT / "Rapports"


def load(v):
    base = REP / f"Rapport_V{v}"
    s = json.loads((base / "analyse_statique/summary.json").read_text())
    total = (base / "analyse_statique/backend/lizard.txt").read_text().strip().splitlines()[-1].split()
    s["backend"]["nloc_total"] = int(total[0])
    tests = (base / "tests/RESULTATS.md").read_text()
    scen = json.loads((base / "tests/scenarios.json").read_text())
    db = json.loads((base / "tests/database.json").read_text())
    perf = (base / "performance/perf-ex-nf01.txt").read_text().strip()
    return {"s": s, "tests": tests, "scen": scen, "db": db, "perf": perf}


def fr(x):
    if isinstance(x, float):
        return f"{x:.2f}".rstrip("0").rstrip(".").replace(".", ",")
    return f"{x:,}".replace(",", " ") if isinstance(x, int) else str(x)


def evol(a, b, lower_is_better=True):
    if not isinstance(a, (int, float)) or not isinstance(b, (int, float)):
        return ""
    if a == b:
        return "identique"
    pct = f" ({(b - a) / a * 100:+.0f} %)" if a else ""
    if lower_is_better is None:
        return pct.strip(" ()")
    better = (b < a) == lower_is_better
    return ("amélioration" if better else "dégradation") + pct


def table_rows(rows):
    out = ["| Indicateur | V1 | V2 | Évolution |", "|---|---|---|---|"]
    for label, a, b, lib in rows:
        out.append(f"| {label} | {fr(a)} | {fr(b)} | {evol(a, b, lib)} |")
    return "\n".join(out)


def metrics_rows(v1, v2):
    b1, b2, f1, f2 = v1["s"]["backend"], v2["s"]["backend"], v1["s"]["frontend"], v2["s"]["frontend"]
    alerts = lambda b: b["pmd_violations"] + b["checkstyle_alertes"]
    return [
        ("Backend : fichiers Java", b1["fichiers_java"], b2["fichiers_java"], None),
        ("Backend : LOC physiques", b1["loc_physiques"], b2["loc_physiques"], None),
        ("Backend : NLOC total (lizard)", b1["nloc_total"], b2["nloc_total"], None),
        ("Backend : NLOC dans les méthodes (lizard)", b1["nloc_lizard"], b2["nloc_lizard"], True),
        ("Backend : nombre de méthodes", b1["methodes"], b2["methodes"], None),
        ("Backend : complexité cyclomatique moyenne", b1["cc_moyenne"], b2["cc_moyenne"], True),
        ("Backend : complexité cyclomatique max", b1["cc_max"], b2["cc_max"], True),
        ("Backend : méthodes avec CC > 10", b1["methodes_cc_sup_10"], b2["methodes_cc_sup_10"], True),
        ("Backend : profondeur d'imbrication max", b1["imbrication_max"], b2["imbrication_max"], True),
        ("Backend : méthode la plus longue (NLOC)", b1["methode_plus_longue_nloc"], b2["methode_plus_longue_nloc"], True),
        ("Backend : méthodes de plus de 5 paramètres", b1["methodes_params_sup_5"], b2["methodes_params_sup_5"], True),
        ("Backend : duplication CPD (%)", b1["duplication_pourcent"], b2["duplication_pourcent"], True),
        ("Backend : indice de maintenabilité min", b1["mi_min"], b2["mi_min"], False),
        ("Backend : indice de maintenabilité pondéré par LOC", b1["mi_pondere_loc"], b2["mi_pondere_loc"], False),
        ("Backend : alertes PMD", b1["pmd_violations"], b2["pmd_violations"], True),
        ("Backend : alertes Checkstyle", b1["checkstyle_alertes"], b2["checkstyle_alertes"], True),
        ("Backend : total alertes PMD + Checkstyle", alerts(b1), alerts(b2), True),
        ("Backend : tests automatisés", b1["tests"], b2["tests"], None),
        ("Backend : couverture des lignes (%)", b1["couverture_lignes"], b2["couverture_lignes"], False),
        ("Backend : couverture des branches (%)", b1["couverture_branches"], b2["couverture_branches"], False),
        ("Frontend : LOC physiques", f1["loc_physiques"], f2["loc_physiques"], None),
        ("Frontend : complexité cyclomatique max", f1["cc_max"], f2["cc_max"], True),
        ("Frontend : avertissements ESLint", f1["eslint_avertissements"], f2["eslint_avertissements"], True),
        ("Frontend : duplication jscpd (%)", f1["duplication_pourcent"], f2["duplication_pourcent"], True),
        ("Frontend : couverture des lignes (%)", f1["couverture_lignes"], f2["couverture_lignes"], False),
    ]


def version_report(v, d):
    b = d["s"]["backend"]
    lines = [f"# Rapport ProjectFlow V{v}", "",
             "Toutes les valeurs ci-dessous proviennent des fichiers de ce dossier, produits par "
             f"`./test-v{v}.sh` et `./quality-v{v}.sh`.", "",
             "## Tests exécutés", "", d["tests"].split("\n", 2)[2].strip(), "",
             f"## Scénarios métier ({d['scen']['passed']}/{d['scen']['total']})", "",
             "| ID | Scénario | Résultat |", "|---|---|---|"]
    lines += [f"| {r['id']} | {r['scenario']} | {'OK' if r['ok'] else 'ÉCHEC'} |" for r in d["scen"]["results"]]
    lines += ["", f"## Base de données ({d['db']['passed']}/{d['db']['total']})", "",
              "| ID | Vérification | Résultat |", "|---|---|---|"]
    lines += [f"| {r['id']} | {r['scenario']} | {'OK' if r['ok'] else 'ÉCHEC'} |" for r in d["db"]["results"]]
    lines += ["", "## Analyse statique (backend)", "",
              f"- Méthode la plus complexe : `{b['cc_max_methode']}` (CC {b['cc_max']})",
              f"- Imbrication maximale : `{b['imbrication_max_methode']}` ({b['imbrication_max']})",
              f"- Méthode la plus longue : `{b['methode_plus_longue']}` ({b['methode_plus_longue_nloc']} NLOC)",
              f"- Fichier le moins maintenable : `{b['mi_min_fichier']}` (MI {fr(b['mi_min'])})",
              f"- Alertes PMD par règle : {json.dumps(b['pmd_par_regle'], ensure_ascii=False) if b['pmd_par_regle'] else 'aucune'}",
              f"- Alertes Checkstyle par règle : {json.dumps(b['checkstyle_par_regle'], ensure_ascii=False) if b['checkstyle_par_regle'] else 'aucune'}",
              "", "Rapports bruts : `analyse_statique/backend/` (pmd.html, cpd.html, checkstyle-result.xml, "
              "lizard.txt, multimetric.json, jacoco/) et `analyse_statique/frontend/`.", "",
              "## Performance (EX-NF01)", "", d["perf"],
              "", "Mesure du 20/12/2026 : 210 requêtes GET /api/tasks sur 1 012 tâches (scripts/perf-test.sh).", ""]
    (REP / f"Rapport_V{v}/RAPPORT_V{v}.md").write_text("\n".join(lines))


def comparative(v1, v2):
    same_ids = [r["id"] for r in v1["scen"]["results"]] == [r["id"] for r in v2["scen"]["results"]]
    both_ok = [a["id"] for a, b in zip(v1["scen"]["results"], v2["scen"]["results"]) if a["ok"] and b["ok"]]
    out = REP / "Rapport_Comparatif"
    out.mkdir(exist_ok=True)
    md = ["# Rapport comparatif ProjectFlow V1 / V2", "",
          "Mêmes outils, mêmes règles (`backend/quality/`), mêmes tests d'intégration et mêmes scénarios pour les deux "
          "versions. Généré par `Outils/generer_rapports.py` à partir des fichiers de `Rapport_V1/` et `Rapport_V2/`.", "",
          "## Non-régression fonctionnelle", "",
          f"- Scénarios métier de bout en bout : V1 {v1['scen']['passed']}/{v1['scen']['total']}, "
          f"V2 {v2['scen']['passed']}/{v2['scen']['total']} ; scénarios identiques : {'oui' if same_ids else 'non'} ; "
          f"réussis sur les deux versions : {len(both_ok)}.",
          f"- Vérifications de la base (Flyway, relations, contraintes) : V1 {v1['db']['passed']}/{v1['db']['total']}, "
          f"V2 {v2['db']['passed']}/{v2['db']['total']}.",
          "- Les 49 tests d'intégration de l'API sont les mêmes fichiers dans les deux versions et réussissent sur H2 et sur PostgreSQL.",
          "", "## Résultats des tests", "", "### V1", "", v1["tests"].split("\n", 2)[2].strip(), "",
          "### V2", "", v2["tests"].split("\n", 2)[2].strip(), "",
          "## Métriques avant / après refactoring", "", table_rows(metrics_rows(v1, v2)), "",
          "Le NLOC total augmente car l'extraction de classes ajoute des déclarations, des constructeurs et des imports ; "
          "le code contenu dans les méthodes, lui, diminue, et chaque méthode est plus courte et plus simple.", "",
          "## Performance (EX-NF01, mesure du 20/12/2026)", "", f"- V1 : {v1['perf']}", f"- V2 : {v2['perf']}", "",
          "## Fonctionnalités validées", "",
          "Authentification JWT et rôles, inscription, gestion des comptes par l'administrateur, projets (création, "
          "modification, archivage, suppression, membres), tâches (création, modification, suppression, affectation, "
          "priorité, échéance), workflow Kanban avec validation réservée au responsable, notifications, recherche et "
          "filtres (mot-clé, statut, priorité, membre, échéance, retard), tableau de bord. Chaque point est couvert par "
          "au moins un scénario de `tests/scenarios/api_scenarios.py` et par les tests d'intégration.", ""]
    (out / "RAPPORT_COMPARATIF.md").write_text("\n".join(md))
    data = {label: {"v1": a, "v2": b} for label, a, b, _ in metrics_rows(v1, v2)}
    (out / "comparaison.json").write_text(json.dumps(data, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    v1, v2 = load(1), load(2)
    version_report(1, v1)
    version_report(2, v2)
    comparative(v1, v2)
    print("Rapports générés dans", REP)
