(function () {
  "use strict";

  var LABELS = { ALL: "All", TO_READ: "To Read", READING: "Reading", FINISHED: "Finished" };
  var books = [];
  var currentFilter = "ALL";

  var listEl = document.getElementById("book-list");
  var emptyEl = document.getElementById("empty");
  var loadingEl = document.getElementById("loading");
  var globalErrorEl = document.getElementById("global-error");
  var formErrorEl = document.getElementById("form-error");

  function api(method, url, body) {
    var opts = { method: method, headers: {} };
    if (body !== undefined) {
      opts.headers["Content-Type"] = "application/json";
      opts.body = JSON.stringify(body);
    }
    return fetch(url, opts).then(function (res) {
      return res.json().catch(function () { return {}; }).then(function (data) {
        if (!res.ok) {
          var err = new Error(data.message || ("Request failed (" + res.status + ")"));
          err.data = data;
          throw err;
        }
        return data;
      });
    });
  }

  function counts() {
    var c = { ALL: books.length, TO_READ: 0, READING: 0, FINISHED: 0 };
    books.forEach(function (b) { if (c[b.status] !== undefined) { c[b.status]++; } });
    return c;
  }

  function render() {
    var c = counts();
    Object.keys(c).forEach(function (k) {
      document.getElementById("count-" + k).textContent = c[k];
    });
    document.querySelectorAll(".filter").forEach(function (btn) {
      var active = btn.getAttribute("data-filter") === currentFilter;
      btn.classList.toggle("active", active);
      btn.setAttribute("aria-pressed", active ? "true" : "false");
    });

    var visible = books.filter(function (b) { return currentFilter === "ALL" || b.status === currentFilter; });
    listEl.innerHTML = "";
    visible.forEach(function (b) { listEl.appendChild(renderBook(b)); });

    if (visible.length === 0) {
      emptyEl.textContent = currentFilter === "ALL"
        ? "No books yet. Add your first book above."
        : "No books in " + LABELS[currentFilter] + " yet.";
      emptyEl.hidden = false;
    } else {
      emptyEl.hidden = true;
    }
  }

  function renderBook(b) {
    var li = document.createElement("li");
    var text = document.createElement("span");
    text.textContent = b.title + " — " + b.author;
    var sel = document.createElement("select");
    sel.setAttribute("aria-label", "Status for " + b.title);
    ["TO_READ", "READING", "FINISHED"].forEach(function (s) {
      var o = document.createElement("option");
      o.value = s;
      o.textContent = LABELS[s];
      if (s === b.status) { o.selected = true; }
      sel.appendChild(o);
    });
    sel.addEventListener("change", function () { changeStatus(b.id, sel.value, sel, b.status); });
    li.appendChild(text);
    li.appendChild(sel);
    return li;
  }

  function changeStatus(id, status, selectEl, previous) {
    globalErrorEl.textContent = "";
    api("PUT", "/api/books/" + encodeURIComponent(id) + "/status", { status: status })
      .then(function (updated) {
        books = books.map(function (b) { return b.id === updated.id ? updated : b; });
        render();
      })
      .catch(function (e) {
        selectEl.value = previous; // no optimistic update
        globalErrorEl.textContent = "Could not update status: " + e.message;
      });
  }

  function clearFormErrors() {
    ["title", "author", "status"].forEach(function (f) {
      document.getElementById(f + "-error").textContent = "";
    });
    formErrorEl.textContent = "";
  }

  document.getElementById("add-form").addEventListener("submit", function (ev) {
    ev.preventDefault();
    clearFormErrors();
    globalErrorEl.textContent = "";
    var payload = {
      title: document.getElementById("title").value,
      author: document.getElementById("author").value,
      status: document.getElementById("status").value
    };
    api("POST", "/api/books", payload)
      .then(function (created) {
        books.push(created);
        document.getElementById("title").value = "";
        document.getElementById("author").value = "";
        render();
      })
      .catch(function (e) {
        var fe = e.data && e.data.fieldErrors;
        if (fe && Object.keys(fe).length) {
          Object.keys(fe).forEach(function (k) {
            var el = document.getElementById(k + "-error");
            if (el) { el.textContent = fe[k]; }
          });
        } else {
          formErrorEl.textContent = e.message;
        }
      });
  });

  document.getElementById("filters").addEventListener("click", function (ev) {
    var btn = ev.target.closest(".filter");
    if (!btn) { return; }
    currentFilter = btn.getAttribute("data-filter");
    render();
  });

  api("GET", "/api/books")
    .then(function (data) {
      books = data;
      loadingEl.hidden = true;
      render();
    })
    .catch(function (e) {
      loadingEl.hidden = true;
      globalErrorEl.textContent = "Could not load books: " + e.message;
    });
})();
