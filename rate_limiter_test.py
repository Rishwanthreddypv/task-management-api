import requests
from concurrent.futures import ThreadPoolExecutor
from getpass import getpass
from collections import Counter

url = "http://localhost:8080/api/tasks?limit=1"

token = getpass("Enter fresh JWT: ")

headers = {"Authorization": f"Bearer {token}"}

def send_request(i):
    response = requests.get(url, headers=headers, timeout=10)
    print(f"Request {i}: {response.status_code}")
    return response.status_code

with ThreadPoolExecutor(max_workers=7) as executor:
    results = list(executor.map(send_request, range(1, 7)))

print("\nSummary:", Counter(results))