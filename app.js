const STORAGE_KEY = "qa-copilot-workspace-v1";

let state = loadState();

function loadState() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY));
    if (saved && saved.requirement && Array.isArray(saved.scenarios) && Array.isArray(saved.testCases)) return saved;
  } catch (_) {}
  return {
    requirement: null,
    scenarios: [],
    testCases: [],
    reviewNotes: []
  };
}

function saveState() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;").replaceAll("'", "&#039;");
}

function showToast(message, isError = false) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.style.background = isError ? "#9f3d44" : "#172033";
  toast.classList.add("show");
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => toast.classList.remove("show"), 3000);
}

function setLoading(button, loading, text) {
  button.disabled = loading;
  if (loading) button.dataset.originalHtml = button.innerHTML;
  if (loading) button.textContent = text;
  else if (button.dataset.originalHtml) button.innerHTML = button.dataset.originalHtml;
}

async function apiJson(url, options) {
  const response = await fetch(url, options);
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function applyResult(result) {
  state.requirement = result.requirement;
  state.scenarios = result.scenarios || [];
  state.testCases = result.testCases || [];
  state.reviewNotes = result.reviewNotes || [];
  saveState();
  renderAll();
  document.getElementById("sourceStatus").textContent = "GENERATED";
  showToast(`${state.scenarios.length} scenarios and ${state.testCases.length} test cases generated`);
}

async function fetchJira() {
  const jiraUrl = document.getElementById("jiraInput").value.trim();
  if (!jiraUrl) {
    showToast("Enter a Jira issue URL or issue key", true);
    return;
  }
  const button = document.getElementById("fetchButton");
  setLoading(button, true, "Fetching...");
  try {
    const result = await apiJson("/api/jira/fetch", {
      method: "POST",
      headers: {"Content-Type": "application/json"},
      body: JSON.stringify({jiraUrl})
    });
    applyRequirement(result);
    document.getElementById("sourceStatus").textContent = "FETCHED";
    showToast(`Fetched ${result.issueKey || "Jira issue"}`);
  } catch (error) {
    document.getElementById("sourceStatus").textContent = "ERROR";
    showToast(error.message, true);
  } finally {
    setLoading(button, false);
  }
}

function applyRequirement(requirement) {
  state.requirement = requirement;
  state.scenarios = [];
  state.testCases = [];
  state.reviewNotes = [];
  document.getElementById("storyTitle").value = requirement.title || "";
  document.getElementById("storyText").value = requirement.description || "";
  saveState();
  renderAll();
}

async function generate() {
  const issueKey = state.requirement?.issueKey || document.getElementById("jiraInput").value.match(/([A-Z][A-Z0-9]+-[0-9]+)/i)?.[1]?.toUpperCase() || "";
  const title = document.getElementById("storyTitle").value.trim();
  const description = document.getElementById("storyText").value.trim();
  if (!title && !description) {
    showToast("Provide a title or requirement description", true);
    return;
  }
  const button = document.getElementById("generateButton");
  setLoading(button, true, "Generating...");
  try {
    const result = await apiJson("/api/generate", {
      method: "POST",
      headers: {"Content-Type": "application/json"},
      body: JSON.stringify({issueKey, title, description})
    });
    applyResult(result);
  } catch (error) {
    showToast(error.message, true);
  } finally {
    setLoading(button, false);
  }
}

function renderRequirement() {
  const r = state.requirement;
  if (!r) {
    document.getElementById("requirementSummary").innerHTML =
      "<p>Fetch or enter a Jira requirement, then generate test scenarios.</p>";
    document.getElementById("requirementDetails").innerHTML =
      "<p class='empty-state'>No requirement loaded.</p>";
    return;
  }
  document.getElementById("requirementSummary").innerHTML =
    `<strong>${escapeHtml(r.issueKey || "Manual requirement")}</strong>
     <span>${escapeHtml(r.title || "")}</span>
     <div class="summary-pills">
       <span>${(r.explicitRequirements || []).length} requirements</span>
       <span>${(r.unclearItems || []).length} unclear items</span>
       <span>${(r.risks || []).length} risks</span>
     </div>`;

  const section = (label, items) => `<section><h3>${label}</h3><ul>${(items || []).map(item =>
    `<li>${escapeHtml(item)}</li>`).join("") || "<li>None identified</li>"}</ul></section>`;
  document.getElementById("requirementDetails").innerHTML =
    section("Explicit requirements", r.explicitRequirements) +
    section("Assumptions", r.assumptions) +
    section("Risks", r.risks) +
    section("Unclear items", r.unclearItems);
  document.getElementById("testCount").textContent = state.scenarios.length;
}

function editableInput(tableName, rowKey, field, value) {
  return `<textarea class="cell-edit" data-table="${tableName}" data-id="${escapeHtml(rowKey)}"
    data-field="${field}" rows="2">${escapeHtml(value)}</textarea>`;
}

function renderScenarios() {
  const tbody = document.querySelector("#scenarioTable tbody");
  const query = document.getElementById("scenarioSearch")?.value.toLowerCase() || "";
  const filtered = state.scenarios.filter(s => Object.values(s).join(" ").toLowerCase().includes(query));
  tbody.innerHTML = filtered.map(s => `<tr>
    <td>${escapeHtml(s.id)}</td>
    <td>${editableInput("scenarios", s.id, "title", s.title)}</td>
    <td>${editableInput("scenarios", s.id, "description", s.description)}</td>
    <td>${editableInput("scenarios", s.id, "type", s.type)}</td>
    <td>${escapeHtml(s.requirementIds)}</td>
    <td>${editableInput("scenarios", s.id, "priority", s.priority)}</td>
  </tr>`).join("") || `<tr><td colspan="6" class="empty-state">No scenarios generated.</td></tr>`;
  document.getElementById("testCount").textContent = state.scenarios.length;
}

function renderTestCases() {
  const tbody = document.querySelector("#testCaseTable tbody");
  const query = document.getElementById("testCaseSearch")?.value.toLowerCase() || "";
  const filtered = state.testCases.filter(c => Object.values(c).join(" ").toLowerCase().includes(query));
  tbody.innerHTML = filtered.map(c => `<tr>
    <td>${escapeHtml(c.id)}</td><td>${escapeHtml(c.scenarioId)}</td>
    <td>${editableInput("testCases", c.id, "title", c.title)}</td>
    <td>${editableInput("testCases", c.id, "preconditions", c.preconditions)}</td>
    <td>${editableInput("testCases", c.id, "testData", c.testData)}</td>
    <td>${editableInput("testCases", c.id, "steps", c.steps)}</td>
    <td>${editableInput("testCases", c.id, "expectedResult", c.expectedResult)}</td>
    <td>${editableInput("testCases", c.id, "priority", c.priority)}</td>
    <td>${editableInput("testCases", c.id, "type", c.type)}</td>
  </tr>`).join("") || `<tr><td colspan="9" class="empty-state">No test cases generated.</td></tr>`;
}

function renderReviewNotes() {
  const tbody = document.querySelector("#reviewTable tbody");
  tbody.innerHTML = (state.reviewNotes || []).map(n => `<tr>
    <td>${escapeHtml(n.id)}</td>
    <td>${editableInput("reviewNotes", n.id, "topic", n.topic)}</td>
    <td>${editableInput("reviewNotes", n.id, "note", n.note)}</td>
    <td>${editableInput("reviewNotes", n.id, "status", n.status)}</td>
  </tr>`).join("") || `<tr><td colspan="4" class="empty-state">No review notes.</td></tr>`;
}

function renderAll() {
  renderRequirement();
  renderScenarios();
  renderTestCases();
  renderReviewNotes();
}

document.addEventListener("change", event => {
  if (!event.target.matches(".cell-edit")) return;
  const tableName = event.target.dataset.table;
  const id = event.target.dataset.id;
  const field = event.target.dataset.field;
  const collection = state[tableName];
  if (!Array.isArray(collection)) return;
  const row = collection.find(item => item.id === id);
  if (row) {
    row[field] = event.target.value;
    saveState();
  }
});

document.querySelectorAll(".nav-item").forEach(button => {
  button.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach(item => item.classList.remove("active"));
    button.classList.add("active");
    document.querySelectorAll(".view").forEach(view => view.classList.remove("active"));
    const name = button.dataset.view;
    document.getElementById(`${name}View`).classList.add("active");
    document.getElementById("pageTitle").textContent =
      name === "generator" ? "Test Case Generator" :
      name === "scenarios" ? "Test Scenarios" :
      name === "testcases" ? "Test Cases" : "Review & Export";
  });
});

document.getElementById("fetchButton").addEventListener("click", fetchJira);
document.getElementById("generateButton").addEventListener("click", generate);
document.getElementById("scenarioSearch").addEventListener("input", renderScenarios);
document.getElementById("testCaseSearch").addEventListener("input", renderTestCases);

document.querySelectorAll("table th[data-sort]").forEach(header => {
  header.style.cursor = "pointer";
  header.addEventListener("click", () => {
    const table = header.closest("table");
    const field = header.dataset.sort;
    const collectionName = table.id === "scenarioTable" ? "scenarios" : "testCases";
    const direction = header.dataset.direction === "asc" ? "desc" : "asc";
    header.dataset.direction = direction;
    state[collectionName].sort((a, b) => String(a[field] ?? "").localeCompare(String(b[field] ?? ""), undefined, {numeric: true}) *
      (direction === "asc" ? 1 : -1));
    saveState();
    collectionName === "scenarios" ? renderScenarios() : renderTestCases();
  });
});

async function exportWorkbook() {
  if (!state.requirement || state.scenarios.length === 0) {
    showToast("Generate test scenarios before exporting", true);
    return;
  }
  const button = document.querySelector("#reviewExportButton");
  setLoading(button, true, "Creating workbook...");
  try {
    const response = await fetch("/api/export", {
      method: "POST",
      headers: {"Content-Type": "application/json"},
      body: JSON.stringify(state)
    });
    if (!response.ok) {
      const body = await response.json().catch(() => ({}));
      throw new Error(body.error || "Workbook export failed");
    }
    const blob = await response.blob();
    const disposition = response.headers.get("Content-Disposition") || "";
    const match = disposition.match(/filename=\"?([^\";]+)\"?/);
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = match ? match[1] : "qa-test-cases.xlsx";
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    showToast("XLSX workbook exported");
  } catch (error) {
    showToast(error.message, true);
  } finally {
    setLoading(button, false);
  }
}

document.getElementById("exportButton").addEventListener("click", exportWorkbook);
document.getElementById("reviewExportButton").addEventListener("click", exportWorkbook);

document.getElementById("addNoteButton").addEventListener("click", () => {
  const number = (state.reviewNotes || []).length + 1;
  state.reviewNotes = state.reviewNotes || [];
  state.reviewNotes.push({id: `REVIEW-${String(number).padStart(3, "0")}`, topic: "Review item", note: "", status: "Open"});
  saveState();
  renderReviewNotes();
});

document.getElementById("themeButton").addEventListener("click", () => document.body.classList.toggle("dark"));

renderAll();
