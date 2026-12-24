// DAY 2 - Email Job Dashboard
const $ = id => document.getElementById(id);
let accessToken = "";
let jobs = [];
let demoIds = new Set();
let busy = false;
let refreshing = false;
let timer;

async function api(path, options = {}) {
    const headers = { ...options.headers };
    if (accessToken) headers.Authorization = "Bearer " + accessToken;
    const response = await fetch(path, { ...options, headers });
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        if (response.status === 401 && accessToken) signOut("Session expired. Sign in again.");
        if (response.status === 429) throw new Error("Rate limit reached. Please try again shortly.");
        throw new Error(data?.message || "Request failed (HTTP " + response.status + ")");
    }
    return data;
}

function displayedJobs() {
    return $("view").value === "demo"
        ? jobs.filter(job => demoIds.has(job.id))
        : jobs;
}

function render() {
    const visible = displayedJobs();
    $("total-count").textContent = visible.length;
    for (const status of ["PENDING", "PROCESSING", "DONE", "DEAD"]) {
        $(status.toLowerCase() + "-count").textContent =
            visible.filter(job => job.status === status).length;
    }

    const tbody = $("job-rows");
    tbody.replaceChildren();

    if (visible.length === 0) {
        const cell = tbody.insertRow().insertCell();
        cell.colSpan = 7;
        cell.textContent = "No email jobs to display.";
    }

    for (const job of visible) {
        const row = tbody.insertRow();
        for (const value of [job.id, job.recipient, job.subject]) {
            row.insertCell().textContent = value;
        }

        const badge = document.createElement("span");
        badge.className = "badge " + job.status.toLowerCase();
        badge.textContent = job.status;
        row.insertCell().append(badge);
        row.insertCell().textContent = job.attempts;
        row.insertCell().textContent = job.status === "PENDING"
            ? new Date(job.nextAttemptAt).toLocaleString()
            : "-";

        const action = row.insertCell();
        if (job.status === "DEAD") {
            const button = document.createElement("button");
            button.textContent = "Retry";
            button.disabled = busy;
            button.addEventListener("click", () => retryJobs([job.id]));
            action.append(button);
        } else {
            action.textContent = "-";
        }
    }

    $("generate").disabled = busy || !$("recipient").value;
    $("retry-all").disabled = busy || !visible.some(job => job.status === "DEAD");
    $("recipient").disabled = busy;
    $("view").disabled = busy;
}

// Poll the real API with one request every two seconds.
async function refreshJobs() {
    if (!accessToken || refreshing || busy) return;
    refreshing = true;
    const session = accessToken;
    try {
        const result = await api("/api/admin/jobs/all");
        if (session !== accessToken || busy) return;
        jobs = result;
        render();
        $("last-updated").textContent = "Updated " + new Date().toLocaleTimeString();
    } catch (error) {
        if (accessToken) $("last-updated").textContent = error.message;
    } finally {
        refreshing = false;
    }
}

$("login-form").addEventListener("submit", async event => {
    event.preventDefault();
    $("login-button").disabled = true;
    $("login-message").textContent = "";
    const username = $("email").value.trim();
    try {
        const login = await api("/api/auth/login", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ username, password: $("password").value })
        });
        accessToken = login.accessToken;
        const users = await api("/api/users");
        $("recipient").replaceChildren();
        for (const user of users) {
            const option = document.createElement("option");
            option.value = user.id;
            option.textContent = user.name + " (" + user.email + ")";
            if (user.email.toLowerCase() === username.toLowerCase()) option.selected = true;
            $("recipient").append(option);
        }
        $("password").value = "";
        $("signed-in").textContent = "Signed in as " + username;
        $("login-panel").hidden = true;
        $("dashboard").hidden = false;
        $("logout").hidden = false;
        await refreshJobs();
        timer = setInterval(refreshJobs, 2000);
    } catch (error) {
        signOut(error.message);
    } finally {
        $("login-button").disabled = false;
    }
});

function signOut(message = "") {
    clearInterval(timer);
    accessToken = "";
    jobs = [];
    demoIds.clear();
    $("view").value = "all";
    $("view").options[1].disabled = true;
    $("dashboard").hidden = true;
    $("logout").hidden = true;
    $("login-panel").hidden = false;
    $("login-message").textContent = message;
    $("action-message").textContent = "";
}

$("logout").addEventListener("click", () => signOut());
$("view").addEventListener("change", render);
$("recipient").addEventListener("change", render);

async function runAction(action) {
    if (busy || !accessToken) return;
    busy = true;
    render();
    try {
        await action();
    } catch (error) {
        $("action-message").textContent = error.message;
    } finally {
        busy = false;
        render();
        await refreshJobs();
    }
}

$("generate").addEventListener("click", () => runAction(async () => {
    $("action-message").textContent = "Creating five tasks...";
    const ids = await api("/api/admin/jobs/demo?userId=" +
        encodeURIComponent($("recipient").value), { method: "POST" });
    demoIds = new Set(ids);
    $("view").options[1].disabled = false;
    $("view").value = "demo";
    $("action-message").textContent = "Five jobs created. The live counters will update as the worker runs.";
}));

function retryJobs(ids) {
    return runAction(async () => {
        let requeued = 0;
        let failed = 0;
        for (const id of ids) {
            if (!accessToken) break;
            try {
                // Reuse the existing DEAD -> PENDING endpoint for every retry.
                await api("/api/admin/jobs/" + id + "/retry", { method: "POST" });
                requeued++;
            } catch {
                failed++;
            }
            // Stay comfortably below NGINX's per-IP rate limit.
            await new Promise(resolve => setTimeout(resolve, 350));
        }
        $("action-message").textContent = requeued + " job(s) requeued for delivery." +
            (failed ? " " + failed + " retry request(s) failed." : "");
    });
}

$("retry-all").addEventListener("click", () =>
    retryJobs(displayedJobs().filter(job => job.status === "DEAD").map(job => job.id)));
