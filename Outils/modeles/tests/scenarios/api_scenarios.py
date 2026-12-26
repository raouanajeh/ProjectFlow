#!/usr/bin/env python3
"""Scénarios métier de bout en bout de ProjectFlow, exécutés contre une API démarrée.

Le même fichier est utilisé pour la V1 et la V2 : il vérifie que le refactoring a conservé
le comportement observable de l'API (codes HTTP, règles de droits, règles métier).

Usage : python3 api_scenarios.py <url_de_base_api> [fichier_rapport.json]
  ex. : python3 api_scenarios.py http://localhost:8091/api resultats.json

Prérequis : la base contient les comptes de démonstration du profil « dev »
(admin@projectflow.tn / Admin@2026). Le script n'utilise que la bibliothèque standard.
"""
import json
import sys
import time
import urllib.error
import urllib.request
from datetime import date, timedelta

API = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else "http://localhost:8080/api"
REPORT = sys.argv[2] if len(sys.argv) > 2 else None
BASE = API[: -len("/api")] if API.endswith("/api") else API
SUFFIX = str(int(time.time()))
PASSWORD = "Scenario@2026"
TODAY = date.today()
results = []


def call(method, path, token=None, body=None, base=API):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(base + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            raw = resp.read().decode()
            return resp.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as err:
        raw = err.read().decode()
        try:
            return err.code, json.loads(raw) if raw else None
        except json.JSONDecodeError:
            return err.code, raw


def check(code, title, condition, detail=""):
    results.append({"id": code, "scenario": title, "ok": bool(condition), "detail": detail})
    print(f"[{'OK ' if condition else 'ECHEC'}] {code} {title}" + (f" ({detail})" if detail and not condition else ""))
    return condition


def expect(code, title, status, expected, extra=True):
    return check(code, title, status == expected and extra, f"HTTP {status}, attendu {expected}")


def login(email, password):
    status, body = call("POST", "/auth/login", body={"email": email, "password": password})
    return status, (body or {}).get("token") if isinstance(body, dict) else None


def main():
    status, body = call("GET", "/actuator/health", base=BASE)
    expect("S01", "L'API répond et son état de santé est UP", status, 200, isinstance(body, dict) and body.get("status") == "UP")

    status, _ = call("GET", "/projects")
    expect("S02", "Une route protégée sans jeton est refusée", status, 401)

    status, _ = login("admin@projectflow.tn", "mauvais-mot-de-passe")
    expect("S03", "Une connexion avec un mauvais mot de passe est refusée", status, 401)

    status, admin = login("admin@projectflow.tn", "Admin@2026")
    if not expect("S04", "L'administrateur de démonstration se connecte (JWT)", status, 200, bool(admin)):
        return

    member_a = f"membre.a.{SUFFIX}@scenario.tn"
    status, body = call("POST", "/auth/register", body={"firstName": "Amel", "lastName": "Scenario",
                                                         "email": member_a, "password": PASSWORD})
    expect("S05", "L'inscription publique crée un compte TEAM_MEMBER", status, 201,
           isinstance(body, dict) and body.get("user", {}).get("role") == "TEAM_MEMBER" and body.get("token"))
    token_a = body.get("token") if isinstance(body, dict) else None
    id_a = body.get("user", {}).get("id") if isinstance(body, dict) else None

    status, body = call("POST", "/auth/register", body={"firstName": "X", "lastName": "Y",
                                                         "email": f"faible.{SUFFIX}@scenario.tn", "password": "court"})
    expect("S06", "Un mot de passe faible est refusé avec le champ en erreur", status, 400,
           isinstance(body, dict) and "password" in (body.get("fieldErrors") or {}))

    manager_email = f"manager.{SUFFIX}@scenario.tn"
    status, body = call("POST", "/users", admin, {"firstName": "Malek", "lastName": "Scenario", "email": manager_email,
                                                  "password": PASSWORD, "role": "PROJECT_MANAGER"})
    expect("S07", "L'administrateur crée un responsable de projet", status, 201)
    member_b = f"membre.b.{SUFFIX}@scenario.tn"
    status, body = call("POST", "/users", admin, {"firstName": "Bilel", "lastName": "Scenario", "email": member_b,
                                                  "password": PASSWORD, "role": "TEAM_MEMBER"})
    expect("S08", "L'administrateur crée un second membre", status, 201)
    id_b = body.get("id") if isinstance(body, dict) else None
    _, manager = login(manager_email, PASSWORD)
    _, token_b = login(member_b, PASSWORD)

    project_body = {"name": f"Projet scénario {SUFFIX}", "description": "Créé par les scénarios automatiques",
                    "startDate": str(TODAY - timedelta(days=10)), "deadline": str(TODAY + timedelta(days=30))}
    status, _ = call("POST", "/projects", token_a, project_body)
    expect("S09", "Un membre d'équipe ne peut pas créer de projet", status, 403)
    status, body = call("POST", "/projects", manager, {**project_body, "deadline": str(TODAY - timedelta(days=20))})
    expect("S10", "Une date limite antérieure à la date de début est refusée", status, 400)
    status, project = call("POST", "/projects", manager, project_body)
    if not expect("S11", "Le responsable crée un projet", status, 201, isinstance(project, dict)):
        return
    pid = project["id"]

    status, _ = call("POST", f"/projects/{pid}/members", manager, {"userId": id_a})
    expect("S12", "Le responsable ajoute un membre au projet", status, 201)
    status, _ = call("POST", f"/projects/{pid}/members", manager, {"userId": id_a})
    expect("S13", "Ajouter deux fois le même membre est un conflit", status, 409)
    status, _ = call("GET", f"/projects/{pid}", token_a)
    expect("S14", "Le membre ajouté voit le projet", status, 200)
    status, _ = call("GET", f"/projects/{pid}", token_b)
    expect("S15", "Un utilisateur non membre ne voit pas le projet", status, 403)

    status, _ = call("POST", "/tasks", manager, {"title": "Hors délai", "projectId": pid,
                                                 "dueDate": str(TODAY + timedelta(days=60))})
    expect("S16", "Une échéance après la date limite du projet est refusée", status, 400)
    status, _ = call("POST", "/tasks", manager, {"title": "", "projectId": pid})
    expect("S17", "Une tâche sans titre est refusée", status, 400)
    word = f"Mot{SUFFIX}"
    status, task = call("POST", "/tasks", manager, {"title": f"Rédiger la spécification {word}", "priority": "HIGH",
                                                    "projectId": pid, "dueDate": str(TODAY + timedelta(days=5))})
    expect("S18", "Le responsable crée une tâche (statut TODO par défaut)", status, 201,
           isinstance(task, dict) and task.get("status") == "TODO" and task.get("priority") == "HIGH")
    tid = task["id"]
    status, late = call("POST", "/tasks", manager, {"title": "Tâche en retard", "priority": "LOW", "projectId": pid,
                                                    "dueDate": str(TODAY - timedelta(days=2))})
    expect("S19", "Le responsable crée une tâche dont l'échéance est passée", status, 201,
           isinstance(late, dict) and late.get("overdue") is True)
    late_id = late["id"] if isinstance(late, dict) else None

    status, _ = call("PATCH", f"/tasks/{tid}/assignee", manager, {"assigneeId": id_b})
    expect("S20", "Affecter une tâche à un non-membre est refusé", status, 400)
    status, body = call("PATCH", f"/tasks/{tid}/assignee", manager, {"assigneeId": id_a})
    expect("S21", "Affecter une tâche à un membre du projet", status, 200,
           isinstance(body, dict) and (body.get("assignee") or {}).get("id") == id_a)
    status, notes = call("GET", "/notifications", token_a)
    expect("S22", "Le membre affecté reçoit une notification TASK_ASSIGNED", status, 200,
           isinstance(notes, list) and any(n.get("type") == "TASK_ASSIGNED" for n in notes))

    status, _ = call("PATCH", f"/tasks/{tid}/status", token_a, {"status": "IN_PROGRESS"})
    expect("S23", "Kanban : le membre passe sa tâche en IN_PROGRESS", status, 200)
    status, _ = call("PATCH", f"/tasks/{tid}/status", token_a, {"status": "REVIEW"})
    expect("S24", "Kanban : le membre passe sa tâche en REVIEW", status, 200)
    status, _ = call("PATCH", f"/tasks/{tid}/status", token_a, {"status": "DONE"})
    expect("S25", "Kanban : le membre ne peut pas valider (DONE)", status, 403)
    status, body = call("PATCH", f"/tasks/{tid}/status", manager, {"status": "DONE"})
    expect("S26", "Kanban : le responsable valide la tâche (DONE)", status, 200,
           isinstance(body, dict) and body.get("completedAt"))
    status, notes = call("GET", "/notifications", manager)
    expect("S27", "Le responsable est notifié des changements de statut", status, 200,
           isinstance(notes, list) and any(n.get("type") == "TASK_STATUS_CHANGED" for n in notes))

    status, found = call("GET", f"/tasks?search={word.upper()}", manager)
    expect("S28", "Recherche par mot-clé du titre, insensible à la casse", status, 200,
           isinstance(found, list) and [t["id"] for t in found] == [tid])
    status, found = call("GET", f"/tasks?projectId={pid}&status=TODO&priority=LOW", manager)
    expect("S29", "Filtres combinés statut + priorité + projet", status, 200,
           isinstance(found, list) and [t["id"] for t in found] == [late_id])
    status, found = call("GET", f"/tasks?projectId={pid}&assigneeId={id_a}", manager)
    expect("S30", "Filtre par membre affecté", status, 200, isinstance(found, list) and [t["id"] for t in found] == [tid])
    status, found = call("GET", f"/tasks?projectId={pid}&overdue=true", manager)
    expect("S31", "Filtre des tâches en retard", status, 200, isinstance(found, list) and [t["id"] for t in found] == [late_id])
    status, found = call("GET", f"/tasks?projectId={pid}&dueFrom={TODAY}&dueTo={TODAY + timedelta(days=10)}", manager)
    expect("S32", "Filtre par intervalle d'échéance", status, 200, isinstance(found, list) and [t["id"] for t in found] == [tid])
    status, _ = call("GET", "/tasks?status=INCONNU", manager)
    expect("S33", "Une valeur de filtre invalide renvoie 400", status, 400)

    status, dash = call("GET", "/dashboard", manager)
    expect("S34", "Tableau de bord : compteurs du projet du responsable", status, 200,
           isinstance(dash, dict) and dash.get("totalProjects") == 1 and dash.get("totalTasks") == 2
           and dash.get("completedTasks") == 1 and dash.get("overdueTasks") == 1 and dash.get("globalProgress") == 50)

    status, body = call("PUT", f"/tasks/{late_id}", manager, {"title": "Tâche en retard (modifiée)", "priority": "URGENT",
                                                             "status": "TODO", "projectId": pid,
                                                             "dueDate": str(TODAY - timedelta(days=2))})
    expect("S35", "Modifier une tâche", status, 200, isinstance(body, dict) and body.get("priority") == "URGENT")

    status, body = call("PATCH", f"/projects/{pid}/archive", manager)
    expect("S36", "Archiver le projet", status, 200, isinstance(body, dict) and body.get("status") == "ARCHIVED")
    status, _ = call("POST", "/tasks", manager, {"title": "Après archivage", "projectId": pid})
    expect("S37", "Un projet archivé refuse les nouvelles tâches", status, 400)

    status, _ = call("PATCH", f"/users/{id_b}/role", manager, {"role": "PROJECT_MANAGER"})
    expect("S38", "Un responsable ne peut pas changer les rôles", status, 403)
    status, body = call("PATCH", f"/users/{id_b}/role", admin, {"role": "PROJECT_MANAGER"})
    expect("S39", "L'administrateur change un rôle", status, 200, isinstance(body, dict) and body.get("role") == "PROJECT_MANAGER")
    status, _ = call("PATCH", f"/users/{id_b}/status", admin, {"active": False})
    expect("S40", "L'administrateur désactive un compte", status, 200)
    status, _ = login(member_b, PASSWORD)
    expect("S41", "Un compte désactivé ne peut plus se connecter", status, 401)

    status, _ = call("DELETE", f"/tasks/{late_id}", manager)
    expect("S42", "Supprimer une tâche", status, 204)
    status, _ = call("DELETE", f"/projects/{pid}", manager)
    expect("S43", "Supprimer le projet", status, 204)
    status, _ = call("GET", f"/projects/{pid}", manager)
    expect("S44", "Le projet supprimé n'existe plus", status, 404)


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # une erreur inattendue est un échec, pas un succès
        check("S99", "Exécution sans erreur inattendue", False, repr(exc))
    passed = sum(r["ok"] for r in results)
    print(f"\nScénarios réussis : {passed}/{len(results)}")
    if REPORT:
        with open(REPORT, "w", encoding="utf-8") as f:
            json.dump({"api": API, "passed": passed, "total": len(results), "results": results}, f,
                      ensure_ascii=False, indent=2)
    sys.exit(0 if passed == len(results) else 1)
