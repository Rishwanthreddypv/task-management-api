# DAY 2 - Review preparation
# Balance existing pagination demo records and add only the missing tasks through the API.
import argparse
import base64
import getpass
import json
import os
import time
import urllib.parse
import urllib.request
from datetime import date

parser = argparse.ArgumentParser(description="Prepare at least 122 tasks with a balanced status split.")
parser.add_argument("--base-url", default="http://localhost:8080")
args = parser.parse_args()
token = os.environ.get("TASK_API_TOKEN") or getpass.getpass("Paste a fresh JWT for the pagination demo owner: ")
token = token.strip().removeprefix("Bearer ").strip()


def call(method, path, body=None):
    request = urllib.request.Request(
        args.base_url + path, method=method,
        headers={"Authorization": "Bearer " + token, "Content-Type": "application/json"},
        data=json.dumps(body).encode() if body is not None else None)
    with urllib.request.urlopen(request, timeout=20) as response:
        result = json.load(response)
    time.sleep(0.35)  # Respect the existing five-requests-per-second gateway.
    return result


def all_tasks():
    tasks = []
    cursor = None
    while True:
        params = {"limit": 100}
        if cursor is not None:
            params["after"] = cursor
        page = call("GET", "/api/tasks?" + urllib.parse.urlencode(params))
        tasks.extend(page["items"])
        cursor = page["nextCursor"]
        if cursor is None:
            return tasks


# The API validates the token before its subject is used to select owned demo tasks.
tasks = all_tasks()
payload = token.split(".")[1]
claims = json.loads(base64.urlsafe_b64decode(payload + "=" * (-len(payload) % 4)))
owner_id = int(claims["sub"])
pending = sum(task["status"] == "PENDING" for task in tasks)
total = max(122, len(tasks))
missing = total - len(tasks)
target_pending = total // 2
new_pending = min(missing, max(0, target_pending - pending))
new_completed = missing - new_pending
difference = pending + new_pending - target_pending

# Only adjust synthetic pagination tasks owned by the authenticated user.
demo_prefixes = ("Day 2 paging task ", "Inserted during pagination ")
demo_tasks = [task for task in tasks
              if task["userId"] == owner_id and task["title"].startswith(demo_prefixes)]
if difference > 0:
    candidates = [task for task in demo_tasks if task["status"] == "PENDING"]
    updated_status = "COMPLETED"
else:
    candidates = [task for task in demo_tasks if task["status"] != "PENDING"]
    updated_status = "PENDING"

if len(candidates) < abs(difference):
    raise SystemExit(
        f"User {owner_id} owns only {len(candidates)} eligible demo tasks; "
        f"{abs(difference)} are needed. Log in as the owner of the paging demo tasks.")

print(f"Before: {len(tasks)} tasks, {pending} PENDING, {len(tasks) - pending} other.")
print(f"Plan: create {new_pending} PENDING and {new_completed} COMPLETED tasks; "
      f"change {abs(difference)} owned pagination demo tasks to {updated_status}.")

for task in candidates[:abs(difference)]:
    body = {field: task[field] for field in ("title", "description", "dueDate", "userId")}
    body["status"] = updated_status
    call("PUT", f"/api/tasks/{task['id']}", body)

statuses = ["PENDING"] * new_pending + ["COMPLETED"] * new_completed
for i, status in enumerate(statuses, 1):
    call("POST", "/api/tasks", {"title": f"Review preparation task {i}",
         "status": status, "userId": owner_id, "dueDate": date.today().isoformat()})

tasks = all_tasks()
counts = {}
for task in tasks:
    counts[task["status"]] = counts.get(task["status"], 0) + 1
print("Final task count:", len(tasks))
print("Status totals:", counts)
print("Review data is ready.")
