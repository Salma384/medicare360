(function () {
    "use strict";

    var shell = document.body;
    var toggleBtn = document.getElementById("sidebarToggle");
    var collapseBtn = document.getElementById("sidebarCollapse");
    var sidebar = document.getElementById("appSidebar");
    var backdrop = document.getElementById("sidebarBackdrop");
    var STORAGE_KEY = "medicare.sidebar.collapsed";

    if (!sidebar) {
        return;
    }

    function setMobileOpen(isOpen) {
        sidebar.classList.toggle("is-open", isOpen);
        if (backdrop) {
            backdrop.classList.toggle("is-visible", isOpen);
        }
        if (toggleBtn) {
            toggleBtn.setAttribute("aria-expanded", String(isOpen));
        }
    }

    if (toggleBtn) {
        toggleBtn.addEventListener("click", function () {
            setMobileOpen(!sidebar.classList.contains("is-open"));
        });
    }

    if (backdrop) {
        backdrop.addEventListener("click", function () {
            setMobileOpen(false);
        });
    }

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && sidebar.classList.contains("is-open")) {
            setMobileOpen(false);
        }
    });

    function applyCollapsed(collapsed) {
        shell.classList.toggle("is-sidebar-collapsed", collapsed);
        if (collapseBtn) {
            collapseBtn.setAttribute("aria-expanded", String(!collapsed));
        }
    }

    try {
        if (window.localStorage && window.localStorage.getItem(STORAGE_KEY) === "true") {
            applyCollapsed(true);
        }
    } catch (e) {
        // Ignore storage errors in restricted contexts
    }

    if (collapseBtn) {
        collapseBtn.addEventListener("click", function () {
            var next = !shell.classList.contains("is-sidebar-collapsed");
            applyCollapsed(next);
            try {
                if (window.localStorage) {
                    window.localStorage.setItem(STORAGE_KEY, String(next));
                }
            } catch (e) {
                // Ignore storage errors
            }
        });
    }
})();
