document.addEventListener("DOMContentLoaded", () => {
  const page = document.body.dataset.page;

  if (page === "login") {
    bindLoginForm();
  }

  if (page === "register") {
    bindRegisterForm();
  }

  if (page === "portal") {
    loadPortal();
  }

  if (page === "journal-detail") {
    loadJournalDetail();
  }
});

async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    credentials: "same-origin",
    ...options,
  });

  let payload = {};
  try {
    payload = await response.json();
  } catch (_error) {
    payload = {};
  }

  if (!response.ok) {
    throw new Error(payload.message || "The request could not be completed.");
  }

  return payload;
}

function bindLoginForm() {
  const form = document.getElementById("login-form");
  const message = document.getElementById("login-message");

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    setMessage(message, "Signing you in...");

    const formData = new FormData(form);
    const body = JSON.stringify({
      email: formData.get("email"),
      password: formData.get("password"),
    });

    try {
      await apiRequest("api/auth/login", {
        method: "POST",
        body,
      });

      setMessage(message, "Success. Redirecting...", "success");
      window.location.href = "portal.html";
    } catch (error) {
      setMessage(message, error.message, "error");
    }
  });
}

function bindRegisterForm() {
  const form = document.getElementById("register-form");
  const message = document.getElementById("register-message");

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    setMessage(message, "Creating your account...");

    const formData = new FormData(form);
    const body = JSON.stringify({
      fullName: formData.get("fullName"),
      email: formData.get("email"),
      password: formData.get("password"),
    });

    try {
      await apiRequest("api/auth/register", {
        method: "POST",
        body,
      });

      setMessage(message, "Account created. Redirecting...", "success");
      window.location.href = "portal.html";
    } catch (error) {
      setMessage(message, error.message, "error");
    }
  });
}

async function loadPortal() {
  const message = document.getElementById("portal-message");
  const formMessage = document.getElementById("journal-form-message");
  const form = document.getElementById("journal-form");
  const previousButton = document.getElementById("previous-page-button");
  const nextButton = document.getElementById("next-page-button");

  const state = {
    page: 1,
    totalPages: 1,
    pageSize: 4,
  };

  try {
    const me = await apiRequest("api/me");
    renderCustomer(me);
    bindLogout("logout-button", message);

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      setMessage(formMessage, "Saving your journal entry...");

      const formData = new FormData(form);
      const body = JSON.stringify({
        title: formData.get("title"),
        content: formData.get("content"),
      });

      try {
        await apiRequest("api/journals", {
          method: "POST",
          body,
        });

        form.reset();
        setMessage(formMessage, "Journal entry saved.", "success");
        await loadJournalPage(state, 1, message);
      } catch (error) {
        setMessage(formMessage, error.message, "error");
      }
    });

    previousButton.addEventListener("click", async () => {
      if (state.page > 1) {
        await loadJournalPage(state, state.page - 1, message);
      }
    });

    nextButton.addEventListener("click", async () => {
      if (state.page < state.totalPages) {
        await loadJournalPage(state, state.page + 1, message);
      }
    });

    await loadJournalPage(state, 1, message);
    setMessage(message, "");
  } catch (error) {
    if (isAuthError(error)) {
      window.location.href = "login.html";
      return;
    }

    setMessage(message, error.message, "error");
  }
}

async function loadJournalPage(state, page, messageElement) {
  setMessage(messageElement, "Loading journal entries...");

  const payload = await apiRequest(`api/journals?page=${page}&pageSize=${state.pageSize}`);
  state.page = payload.pagination.page;
  state.totalPages = payload.pagination.totalPages;

  renderJournalCards(payload.journals);
  renderPagination(state);

  if (!payload.journals.length) {
    setMessage(messageElement, "No journal entries yet. Write your first one above.");
    return;
  }

  setMessage(messageElement, "");
}

function renderCustomer(payload) {
  document.getElementById("app-name").textContent = payload.appName;
  document.getElementById("portal-name").textContent = `${payload.customer.fullName}'s journal`;
  document.getElementById("portal-email").textContent = payload.customer.email;
}

function renderJournalCards(journals) {
  const grid = document.getElementById("journal-grid");

  if (!journals.length) {
    grid.innerHTML = `
      <article class="journal-card journal-card--empty">
        <p>No journal entries have been saved yet.</p>
      </article>
    `;
    return;
  }

  grid.innerHTML = journals.map((journal) => `
    <article class="journal-card">
      <p class="journal-card__date">${escapeHtml(journal.createdAt)}</p>
      <h3>${escapeHtml(journal.title)}</h3>
      <p class="journal-card__preview">${escapeHtml(journal.preview)}</p>
      <a class="button button--ghost" href="journal.html?id=${journal.id}">Read full entry</a>
    </article>
  `).join("");
}

function renderPagination(state) {
  document.getElementById("page-indicator").textContent = `Page ${state.page} of ${state.totalPages}`;
  document.getElementById("previous-page-button").disabled = state.page <= 1;
  document.getElementById("next-page-button").disabled = state.page >= state.totalPages;
}

async function loadJournalDetail() {
  const message = document.getElementById("detail-message");
  const params = new URLSearchParams(window.location.search);
  const journalId = params.get("id");

  if (!journalId) {
    setMessage(message, "No journal entry id was provided.", "error");
    return;
  }

  try {
    const me = await apiRequest("api/me");
    const payload = await apiRequest(`api/journals/${journalId}`);

    document.getElementById("detail-app-name").textContent = me.appName;
    document.getElementById("detail-title").textContent = payload.journal.title;
    document.getElementById("detail-meta").textContent = `Created ${payload.journal.createdAt} | Updated ${payload.journal.updatedAt}`;
    document.getElementById("detail-content").innerHTML = formatJournalBody(payload.journal.content);

    bindLogout("detail-logout-button", message);
    setMessage(message, "");
  } catch (error) {
    if (isAuthError(error)) {
      window.location.href = "login.html";
      return;
    }

    setMessage(message, error.message, "error");
  }
}

function bindLogout(buttonId, messageElement) {
  const logoutButton = document.getElementById(buttonId);

  logoutButton.addEventListener("click", async () => {
    try {
      await apiRequest("api/auth/logout", {
        method: "POST",
        body: JSON.stringify({}),
      });

      window.location.href = "login.html";
    } catch (error) {
      setMessage(messageElement, error.message, "error");
    }
  });
}

function isAuthError(error) {
  return error.message === "You are not signed in." || error.message === "Your session is no longer valid.";
}

function formatJournalBody(content) {
  return escapeHtml(content).replaceAll("\n", "<br>");
}

function setMessage(element, text, state = "") {
  element.textContent = text;
  element.classList.remove("is-error", "is-success");

  if (state === "error") {
    element.classList.add("is-error");
  }

  if (state === "success") {
    element.classList.add("is-success");
  }
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll("\"", "&quot;")
    .replaceAll("'", "&#39;");
}
