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

document.querySelectorAll('.lang-switch a').forEach(link => {
    const next = new URL(location.href);
    next.searchParams.set('lang',link.textContent.trim().toLowerCase());
    next.searchParams.delete('refresh');
    link.href=next.href;
});
document.querySelector('#doctor-queue')?.addEventListener('submit', async event => {
    event.preventDefault();
    const form=event.currentTarget;
    const lang=document.documentElement.lang==='en';
    const action=event.submitter.value;
    if (['cancel','complete'].includes(action) && !confirm(lang?'Confirm this action?':'Confirmer cette action ?')) return;
    const output=form.querySelector('output');
    const body=new URLSearchParams(new FormData(form));
    body.set('action',action);
    try {
        const reply=await fetch(form.action,{method:'POST',body,redirect:'error'});
        if(!reply.ok) throw Error();
        const data=await reply.json();
        if(action==='start') {
            const url=new URL(form.action);
            url.pathname=url.pathname.replace('/medecin/file','/chat');
            url.searchParams.set('consultationId',data.rendezVousId);
            location.assign(url);
        }
        output.textContent=lang?'Queue updated':'File actualisée';
    } catch {
        output.textContent=lang?'Appointment unavailable or access denied':'Rendez-vous indisponible ou accès refusé';
    }
});
