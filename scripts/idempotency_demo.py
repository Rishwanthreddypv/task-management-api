# DAY 2 - Mini Project 3 - System Design
# Purpose: Demonstrate sequential replays, concurrent first requests and HTTP 422.
import argparse
import getpass
import json
import os
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor
from datetime import date

parser = argparse.ArgumentParser(description="Demonstrate durable task idempotency.")
parser.add_argument("--user-id", type=int, required=True, help="Assigned user ID")
parser.add_argument("--base-url", default="http://localhost:8080")
args = parser.parse_args()
token = os.environ.get("TASK_API_TOKEN") or getpass.getpass("Fresh access token: ")
body = {"title": "Day 2 idempotent task", "status": "PENDING",
        "dueDate": date.today().isoformat(), "userId": args.user_id}


def create(key, payload):
    request = urllib.request.Request(
        args.base_url + "/api/tasks", data=json.dumps(payload).encode(), method="POST",
        headers={"Authorization": "Bearer " + token, "Content-Type": "application/json",
                 "Idempotency-Key": key})
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        return error.code, json.load(error)


def expect_created(result):
    status, data = result
    if status != 201:
        raise RuntimeError(f"Expected 201, received {status}: {data}")
    return data["id"]


key = str(uuid.uuid4())
ids = []
for _ in range(3):
    ids.append(expect_created(create(key, body)))
    time.sleep(0.3)  # Stay below the NGINX 5 req/s limit.
print("Sequential key:", key, "task IDs:", ids)
if len(set(ids)) != 1:
    raise RuntimeError("Sequential replay created duplicate tasks")

# A new key exercises concurrent first requests, not merely cached responses.
time.sleep(2)
concurrent_key = str(uuid.uuid4())
with ThreadPoolExecutor(max_workers=2) as pool:
    futures = [pool.submit(create, concurrent_key, body) for _ in range(2)]
    concurrent_ids = [expect_created(f.result()) for f in futures]
print("Concurrent key:", concurrent_key, "task IDs:", concurrent_ids)
if len(set(concurrent_ids)) != 1 or concurrent_ids[0] == ids[0]:
    raise RuntimeError("Concurrent idempotency failed")

time.sleep(0.3)
status, error = create(key, {**body, "title": "Different body"})
print("Changed body:", status, error)
if status != 422:
    raise RuntimeError("Expected HTTP 422 for changing a used key")
print("PASS: two unique keys created exactly two distinct task IDs.")
