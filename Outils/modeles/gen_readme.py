from pathlib import Path
import re
tpl = Path("Outils/modeles/README.tpl.md").read_text()
def results(v):
    t = Path(f"Rapports/Rapport_V{v}/tests/RESULTATS.md").read_text().split("\n", 2)[2]
    t = t.split("\n\nJournaux")[0].strip()
    return t + f"\n\nAnalyse statique (`./quality-v{v}.sh`) : voir `../Rapports/Rapport_V{v}/RAPPORT_V{v}.md`."
v1_specific = Path("Outils/modeles/v1_specific.md").read_text()
v2_specific = Path("Outils/modeles/v2_specific.md").read_text()
cfg = {1: dict(BACK=8081, FRONT=4201, E2E=8091, DBPORT=5441, JARVERSION="1.0.0",
               TITLE="code initial (avant refactoring)",
               INTRO="Version initiale fonctionnelle, exportée du tag Git `v1.0`. Elle contient volontairement des défauts de conception documentés, corrigés dans `ProjectFlow_V2`.",
               SPECIFIC=v1_specific),
       2: dict(BACK=8082, FRONT=4202, E2E=8092, DBPORT=5442, JARVERSION="2.0.0",
               TITLE="code final refactoré",
               INTRO="Version refactorée, exportée du tag Git `v2.0`. Elle conserve toutes les fonctionnalités de `ProjectFlow_V1` avec une conception corrigée (SOLID, Clean Code).",
               SPECIFIC=v2_specific)}
for v, c in cfg.items():
    t = tpl.replace("@V@", str(v)).replace("@RESULTS@", results(v))
    for k, val in c.items(): t = t.replace(f"@{k}@", str(val))
    left = re.findall(r"@[A-Z0-9]+@", t)
    assert not left, left
    Path(f"ProjectFlow_V{v}/README.md").write_text(t)
print("ok")
