(function () {
    "use strict";

    var root = document.getElementById("waitingRoomRoot");
    if (!root) {
        return;
    }

    var rdvId = root.getAttribute("data-rdv-id");
    var statusUrl = root.getAttribute("data-status-url");
    if (!rdvId || !statusUrl) {
        return;
    }

    var positionEl = document.getElementById("wrPositionValue");
    var aheadEl = document.getElementById("wrAheadValue");
    var estimateEl = document.getElementById("wrEstimateValue");
    var badgeEl = document.getElementById("wrStatusBadge");
    var updatedEl = document.getElementById("wrUpdatedAt");
    var loadingEl = document.getElementById("wrLoading");
    var readyBanner = document.getElementById("doctorReadyBanner");
    var f29Slot = document.getElementById("f29IntegrationSlot");
    var networkErrorEl = document.getElementById("wrNetworkError");
    var refreshBtn = document.getElementById("wrRefreshBtn");

    var statusLabels = {
        EN_ATTENTE: root.getAttribute("data-label-en-attente") || "EN_ATTENTE",
        MEDECIN_PRET: root.getAttribute("data-label-medecin-pret") || "MEDECIN_PRET",
        EN_COURS: root.getAttribute("data-label-en-cours") || "EN_COURS",
        TERMINEE: root.getAttribute("data-label-terminee") || "TERMINEE",
        ANNULEE: root.getAttribute("data-label-annulee") || "ANNULEE"
    };

    var statusClasses = {
        EN_ATTENTE: "wr-status-waiting",
        MEDECIN_PRET: "wr-status-doctor_ready",
        EN_COURS: "wr-status-in_progress",
        TERMINEE: "wr-status-completed",
        ANNULEE: "wr-status-cancelled"
    };

    var timerId = null;

    function setLoading(visible) {
        if (loadingEl) {
            loadingEl.classList.toggle("is-hidden", !visible);
        }
    }

    function showNetworkError(show) {
        if (!networkErrorEl) {
            return;
        }
        networkErrorEl.textContent = show ? (root.getAttribute("data-error-network") || "Error") : "";
        networkErrorEl.classList.toggle("is-hidden", !show);
    }

    function applyUpdate(data) {
        if (positionEl) {
            positionEl.textContent = data.position > 0 ? String(data.position) : "-";
        }
        if (aheadEl) {
            aheadEl.textContent = data.position > 0 ? String(data.patientsDevant) : "-";
        }
        if (estimateEl) {
            estimateEl.textContent = String(data.tempsAttenteEstimeMinutes);
        }
        if (updatedEl && data.derniereMiseAJour) {
            updatedEl.textContent = data.derniereMiseAJour;
        }
        if (badgeEl && data.statut) {
            badgeEl.textContent = statusLabels[data.statut] || data.statut;
            badgeEl.className = "wr-status " + (statusClasses[data.statut] || "wr-status-waiting");
        }
        if (readyBanner) {
            readyBanner.classList.toggle("is-hidden", data.statut !== "MEDECIN_PRET");
        }
        if (f29Slot) {
            f29Slot.classList.toggle("is-hidden", data.statut !== "EN_COURS");
        }
        if (data.statut === "TERMINEE" || data.statut === "ANNULEE") {
            if (timerId !== null) {
                window.clearInterval(timerId);
                timerId = null;
            }
        }
    }

    function pollStatus() {
        setLoading(true);
        var url = statusUrl + "?rdvId=" + encodeURIComponent(rdvId);
        fetch(url, {
            method: "GET",
            headers: { "Accept": "application/json" },
            credentials: "same-origin"
        })
            .then(function (response) {
                if (!response.ok) {
                    throw new Error("HTTP " + response.status);
                }
                return response.json();
            })
            .then(function (data) {
                showNetworkError(false);
                applyUpdate(data);
            })
            .catch(function () {
                showNetworkError(true);
            })
            .finally(function () {
                setLoading(false);
            });
    }

    if (refreshBtn) {
        refreshBtn.addEventListener("click", pollStatus);
    }

    timerId = window.setInterval(pollStatus, 10000);
})();
