"use strict";

const $ = (selector) => document.querySelector(selector);

function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function formatTime(iso) {
  return iso ? new Date(iso).toLocaleString() : "";
}

/* ---------- messages ---------- */

function showMessage(text, kind, details) {
  const box = $("#message");
  box.className = kind;
  box.innerHTML = esc(text) + (details && details.length
    ? "<ul>" + details.map((d) => "<li>" + esc(d) + "</li>").join("") + "</ul>" : "");
  box.hidden = false;
}

function clearMessage() {
  $("#message").hidden = true;
}

/* ---------- API helper: every error uses the same JSON shape (ApiError) ---------- */

async function api(method, path, body) {
  const options = { method, headers: {} };
  if (body !== undefined) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }
  const response = await fetch(path, options);
  if (response.status === 204) {
    return null;
  }
  let data = null;
  try {
    data = await response.json();
  } catch (e) {
    data = null;
  }
  if (!response.ok) {
    const error = new Error((data && data.message) || ("Request failed with status " + response.status));
    error.details = (data && data.details) || [];
    throw error;
  }
  return data;
}

async function run(action) {
  try {
    clearMessage();
    await action();
  } catch (error) {
    showMessage(error.message, "error", error.details);
  }
}

/* ---------- tabs ---------- */

document.querySelectorAll("#tabs button").forEach((button) => {
  button.addEventListener("click", () => {
    document.querySelectorAll("#tabs button").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
    button.classList.add("active");
    $("#" + button.dataset.tab).classList.add("active");
    clearMessage();
    if (button.dataset.tab === "outreach") {
      run(loadOutreachChoices);
    }
  });
});

function fillTable(selector, rows, columns, emptyText) {
  const body = $(selector + " tbody");
  if (!rows.length) {
    body.innerHTML = '<tr><td class="empty" colspan="' + columns + '">' + esc(emptyText) + "</td></tr>";
    return;
  }
  body.innerHTML = rows.join("");
}

/* ---------- candidates ---------- */

async function loadCandidates() {
  const candidates = await api("GET", "/api/candidates");
  fillTable("#candidate-table", candidates.map((c) =>
    "<tr><td>" + c.id + "</td><td>" + esc(c.fullName) + "</td><td>" + esc(c.email) + "</td><td>" + esc(c.primaryRole)
    + "</td><td>" + c.yearsOfExperience + "</td><td>" + esc((c.skills || []).join(", "))
    + '</td><td><button class="danger" data-delete-candidate="' + c.id + '">Delete</button></td></tr>'),
    7, "No candidates yet.");
}

$("#candidate-form").addEventListener("submit", (event) => {
  event.preventDefault();
  run(async () => {
    const form = new FormData(event.target);
    const skills = String(form.get("skills") || "").split(",").map((s) => s.trim()).filter(Boolean);
    await api("POST", "/api/candidates", {
      fullName: form.get("fullName"),
      email: form.get("email"),
      phone: form.get("phone"),
      primaryRole: form.get("primaryRole"),
      yearsOfExperience: form.get("yearsOfExperience") === "" ? null : Number(form.get("yearsOfExperience")),
      workAuthorization: form.get("workAuthorization"),
      currentLocation: form.get("currentLocation"),
      skills: skills,
    });
    event.target.reset();
    showMessage("Candidate added.", "ok");
    await loadCandidates();
  });
});

$("#candidate-table").addEventListener("click", (event) => {
  const id = event.target.dataset.deleteCandidate;
  if (id && confirm("Delete candidate " + id + "?")) {
    run(async () => {
      await api("DELETE", "/api/candidates/" + id);
      showMessage("Candidate deleted.", "ok");
      await loadCandidates();
    });
  }
});

/* ---------- jobs ---------- */

async function loadJobs() {
  const jobs = await api("GET", "/api/jobs");
  fillTable("#job-table", jobs.map((j) =>
    "<tr><td>" + j.id + "</td><td>" + esc(j.title) + "</td><td>" + esc(j.location) + "</td><td>"
    + esc(formatTime(j.postedAt)) + "</td><td>" + esc(j.recruiterName) + "<br><small>" + esc(j.recruiterCompany)
    + "</small></td><td>" + esc(j.recruiterEmail)
    + '</td><td><button class="danger" data-delete-job="' + j.id + '">Delete</button></td></tr>'),
    7, "No job posts yet. Import the sample JSON above.");
}

$("#job-table").addEventListener("click", (event) => {
  const id = event.target.dataset.deleteJob;
  if (id && confirm("Delete job " + id + "?")) {
    run(async () => {
      await api("DELETE", "/api/jobs/" + id);
      showMessage("Job deleted.", "ok");
      await loadJobs();
    });
  }
});

$("#import-file").addEventListener("change", async (event) => {
  const file = event.target.files[0];
  if (file) {
    $("#import-text").value = await file.text();
  }
});

$("#import-button").addEventListener("click", () => run(async () => {
  let posts;
  try {
    posts = JSON.parse($("#import-text").value);
  } catch (e) {
    throw new Error("The text is not valid JSON: " + e.message);
  }
  const result = await api("POST", "/api/jobs/import", posts);
  const summary = $("#import-result");
  summary.hidden = false;
  summary.textContent = "Received " + result.received + ", imported " + result.imported + ", duplicates skipped "
    + result.duplicatesSkipped + ", invalid skipped " + result.invalidSkipped + "\n\n" + result.messages.join("\n");
  await loadJobs();
}));

$("#stats-button").addEventListener("click", () => run(async () => {
  const stats = await api("GET", "/api/jobs/stats");
  const box = $("#stats-result");
  box.hidden = false;
  box.textContent = JSON.stringify(stats, null, 2);
}));

/* ---------- filter ---------- */

$("#filter-form").addEventListener("submit", (event) => {
  event.preventDefault();
  run(async () => {
    const form = new FormData(event.target);
    const params = new URLSearchParams();
    ["role", "location", "hours"].forEach((name) => {
      const value = String(form.get(name) || "").trim();
      if (value) {
        params.set(name, value);
      }
    });
    const result = await api("GET", "/api/jobs/filter?" + params.toString());
    const rejected = Object.entries(result.rejectedByReason).map(([k, v]) => k + ": " + v).join(", ") || "none";
    $("#filter-summary").textContent = result.matchedPosts + " of " + result.totalPosts + " posts match (last "
      + result.hoursBack + " hours). Rejected - " + rejected;
    fillTable("#filter-table", result.matches.map((j) =>
      "<tr><td>" + esc(j.title) + "</td><td>" + esc(j.location) + "</td><td>" + esc(formatTime(j.postedAt))
      + "</td><td>" + esc(j.recruiterName) + "</td><td>" + esc(j.recruiterEmail) + "</td></tr>"),
      5, "No matching posts.");
  });
});

/* ---------- recruiter extractor ---------- */

$("#extract-button").addEventListener("click", () => run(async () => {
  const info = await api("POST", "/api/recruiters/extract", { text: $("#extract-text").value });
  const box = $("#extract-result");
  box.hidden = false;
  box.textContent = JSON.stringify(info, null, 2);
}));

/* ---------- outreach ---------- */

async function loadOutreachChoices() {
  const [candidates, jobs] = await Promise.all([api("GET", "/api/candidates"), api("GET", "/api/jobs")]);
  $("#outreach-candidate").innerHTML = candidates.map((c) =>
    '<option value="' + c.id + '">' + esc(c.fullName + " - " + c.primaryRole) + "</option>").join("");
  $("#outreach-job").innerHTML = jobs.map((j) =>
    '<option value="' + j.id + '">' + esc(j.title + " (" + j.location + ")") + "</option>").join("");
  await loadLog();
}

function outreachRequest() {
  const form = new FormData($("#outreach-form"));
  return {
    candidateId: Number(form.get("candidateId")) || null,
    jobId: Number(form.get("jobId")) || null,
    templateType: form.get("templateType"),
  };
}

function showDraft(draft) {
  const box = $("#draft-result");
  box.hidden = false;
  box.textContent = "To: " + draft.to + "\nSubject: " + draft.subject + "\nStatus: " + draft.status
    + "  (" + draft.note + ")\n\n" + draft.body;
}

$("#draft-button").addEventListener("click", () => run(async () => {
  showDraft(await api("POST", "/api/outreach/draft", outreachRequest()));
}));

$("#send-button").addEventListener("click", () => run(async () => {
  showDraft(await api("POST", "/api/outreach/send", outreachRequest()));
  showMessage("Simulated send stored in the log. No real e-mail was sent.", "ok");
  await loadLog();
}));

async function loadLog() {
  const log = await api("GET", "/api/outreach/log");
  fillTable("#log-table", log.map((l) =>
    "<tr><td>" + l.logId + "</td><td>" + esc(l.to) + "</td><td>" + esc(l.subject) + "</td><td>" + esc(l.status)
    + "</td><td>" + esc(formatTime(l.createdAt)) + "</td></tr>"), 5, "Nothing has been (simulated) sent yet.");
}

/* ---------- start ---------- */

run(async () => {
  await loadCandidates();
  await loadJobs();
});
