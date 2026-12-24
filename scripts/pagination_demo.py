# DAY 2 - Mini Project 3 - System Design
# Purpose: Create 50 tasks, insert more while paging and verify stable ID traversal.
import argparse
import getpass
import json
import os
import time
import urllib.parse
import urllib.request
from datetime import date

parser = argparse.ArgumentParser(description="Demonstrate stable cursor pagination.")
parser.add_argument("--user-id", type=int, required=True, help="Assigned user ID")
parser.add_argument("--base-url", default="http://localhost:8080")
args = parser.parse_args()
token = os.environ.get("TASK_API_TOKEN") or getpass.getpass("Fresh access token: ")


def request(path, body=None):
    payload = None if body is None else json.dumps(body).encode()
    headers = {"Authorization": "Bearer " + token, "Content-Type": "application/json"}
    req = urllib.request.Request(args.base_url + path, data=payload, headers=headers)
    with urllib.request.urlopen(req, timeout=20) as response:
        result = json.load(response)
    time.sleep(0.3)  # Stay below the existing NGINX rate limit.
    return result


def create(title):
    return request("/api/tasks", {
        "title": title, "status": "PENDING",
        "dueDate": date.today().isoformat(), "userId": args.user_id
    })["id"]


def page(cursor=None):
    params = {"limit": 10, "userId": args.user_id}
    if cursor is not None:
        params["after"] = cursor
    return request("/api/tasks?" + urllib.parse.urlencode(params))


original_ids = {create(f"Day 2 paging task {i+1}") for i in range(50)}
print("Created 50 tasks:", sorted(original_ids, reverse=True))
current = page()
inserted_ids = {create(f"Inserted during pagination {i+1}") for i in range(3)}
print("Inserted after page 1 was fetched:", sorted(inserted_ids, reverse=True))

seen = []
page_number = 1
while True:
    ids = [task["id"] for task in current["items"]]
    print(f"Page {page_number}:", ids, "nextCursor:", current["nextCursor"])
    seen.extend(ids)
    cursor = current["nextCursor"]
    if cursor is None:
        break
    if not ids or str(ids[-1]) != cursor:
        raise RuntimeError("Invalid next cursor")
    current = page(cursor)
    page_number += 1

if len(seen) != len(set(seen)):
    raise RuntimeError("Duplicate task IDs while paging")
if original_ids - set(seen):
    raise RuntimeError(f"Missing original task IDs: {original_ids - set(seen)}")
if inserted_ids & set(seen):
    raise RuntimeError("Newly inserted tasks appeared in the existing traversal")
print("PASS: every unchanged original task was retrieved exactly once.")
