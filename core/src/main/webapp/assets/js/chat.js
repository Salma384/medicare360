(function () {
    "use strict";

    var root = document.getElementById("chatRoot");
    if (!root) {
        return;
    }

    var consultationId = root.getAttribute("data-consultation-id");
    var currentUserId = root.getAttribute("data-current-user-id");
    var isActive = root.getAttribute("data-active") === "true";
    var wsPath = root.getAttribute("data-ws-path");
    var historyUrl = root.getAttribute("data-history-url");

    if (!consultationId || !wsPath) {
        return;
    }

    var messagesEl = document.getElementById("chatMessages");
    var emptyEl = document.getElementById("chatEmptyState");
    var badgeEl = document.getElementById("chatConnectionBadge");
    var errorEl = document.getElementById("chatErrorBanner");
    var formEl = document.getElementById("chatForm");
    var inputEl = document.getElementById("chatInput");
    var loadMoreBtn = document.getElementById("chatLoadMoreBtn");

    var statusTexts = {
        connecting: root.getAttribute("data-status-connecting") || "Connecting...",
        connected: root.getAttribute("data-status-connected") || "Connected",
        reconnecting: root.getAttribute("data-status-reconnecting") || "Reconnecting...",
        disconnected: root.getAttribute("data-status-disconnected") || "Disconnected"
    };

    var roleLabels = {
        MEDECIN: root.getAttribute("data-role-medecin") || "MEDECIN",
        PATIENT: root.getAttribute("data-role-patient") || "PATIENT"
    };

    var socket = null;
    var retries = 0;
    var maxRetries = 5;
    var hasConnectedOnce = false;
    var nextPage = parseInt(root.getAttribute("data-next-page") || "-1", 10);
    var seenMessageIds = new Set();

    if (messagesEl) {
        var existingBubbles = messagesEl.querySelectorAll("[data-msg-id]");
        existingBubbles.forEach(function (el) {
            var id = el.getAttribute("data-msg-id");
            if (id) {
                seenMessageIds.add(String(id));
            }
        });
    }

    function setConnectionState(state) {
        if (!badgeEl) {
            return;
        }
        badgeEl.textContent = statusTexts[state] || state;
        badgeEl.className = "chat-conn chat-conn-" + (state === "connected" ? "connected" : (state === "disconnected" ? "disconnected" : "connecting"));
    }

    function showError(msg) {
        if (!errorEl) {
            return;
        }
        errorEl.textContent = msg || "";
        errorEl.classList.toggle("is-hidden", !msg);
    }

    function createMessageElement(msg) {
        var article = document.createElement("article");
        article.className = "chat-bubble " + (msg.senderId === currentUserId ? "is-own" : "is-peer");
        if (msg.id !== null && msg.id !== undefined) {
            article.setAttribute("data-msg-id", String(msg.id));
        }

        var meta = document.createElement("div");
        meta.className = "chat-bubble-meta";

        var author = document.createElement("strong");
        author.textContent = msg.senderId || "";
        meta.appendChild(author);

        var roleSpan = document.createElement("span");
        roleSpan.textContent = " (" + (roleLabels[msg.senderRole] || msg.senderRole || "") + ")";
        meta.appendChild(roleSpan);

        var timeSpan = document.createElement("span");
        timeSpan.textContent = " · " + (msg.sentAt || "");
        meta.appendChild(timeSpan);

        var body = document.createElement("p");
        body.className = "chat-bubble-text";
        body.textContent = msg.content || "";

        article.appendChild(meta);
        article.appendChild(body);
        return article;
    }

    function appendMessage(msg) {
        if (!messagesEl) {
            return;
        }
        if (msg.id !== null && msg.id !== undefined) {
            var key = String(msg.id);
            if (seenMessageIds.has(key)) {
                return;
            }
            seenMessageIds.add(key);
        }
        if (emptyEl) {
            emptyEl.remove();
            emptyEl = null;
        }
        messagesEl.appendChild(createMessageElement(msg));
        messagesEl.scrollTop = messagesEl.scrollHeight;
    }

    function prependOlderMessages(messages) {
        if (!messagesEl || !Array.isArray(messages) || messages.length === 0) {
            return;
        }
        if (emptyEl) {
            emptyEl.remove();
            emptyEl = null;
        }
        var fragment = document.createDocumentFragment();
        messages.forEach(function (msg) {
            if (msg.id !== null && msg.id !== undefined) {
                var key = String(msg.id);
                if (seenMessageIds.has(key)) {
                    return;
                }
                seenMessageIds.add(key);
            }
            fragment.appendChild(createMessageElement(msg));
        });
        messagesEl.insertBefore(fragment, messagesEl.firstChild);
    }

    function syncMissedMessages() {
        if (!historyUrl) {
            return;
        }
        var collectedPages = [];

        function fetchPage(pageIndex) {
            var url = historyUrl + "?consultationId=" + encodeURIComponent(consultationId) + "&page=" + pageIndex;
            return fetch(url, { credentials: "same-origin" })
                .then(function (resp) {
                    return resp.ok ? resp.json() : null;
                })
                .then(function (pageData) {
                    if (!pageData || !Array.isArray(pageData.messages) || pageData.messages.length === 0) {
                        return;
                    }
                    var reachedSeen = false;
                    var unseenInPage = [];
                    pageData.messages.forEach(function (m) {
                        if (m.id !== null && m.id !== undefined && seenMessageIds.has(String(m.id))) {
                            reachedSeen = true;
                        } else {
                            unseenInPage.push(m);
                        }
                    });
                    if (unseenInPage.length > 0) {
                        collectedPages.unshift(unseenInPage);
                    }
                    if (!reachedSeen && pageData.hasMore) {
                        return fetchPage(pageIndex + 1);
                    }
                });
        }

        fetchPage(0)
            .then(function () {
                collectedPages.forEach(function (pageMessages) {
                    pageMessages.forEach(appendMessage);
                });
            })
            .catch(function () {
                // Non-fatal: live WebSocket remains active
            });
    }

    function connectWebSocket() {
        if (!isActive) {
            setConnectionState("disconnected");
            return;
        }
        var proto = window.location.protocol === "https:" ? "wss:" : "ws:";
        var url = proto + "//" + window.location.host + wsPath + encodeURIComponent(consultationId);
        setConnectionState(retries > 0 ? "reconnecting" : "connecting");

        socket = new WebSocket(url);

        socket.addEventListener("open", function () {
            var reconnected = hasConnectedOnce;
            hasConnectedOnce = true;
            retries = 0;
            showError("");
            setConnectionState("connected");
            if (reconnected) {
                syncMissedMessages();
            }
        });

        socket.addEventListener("message", function (event) {
            try {
                var payload = JSON.parse(event.data);
                if (payload.type === "message" && payload.data) {
                    showError("");
                    appendMessage(payload.data);
                } else if (payload.type === "error") {
                    showError(payload.message || root.getAttribute("data-error-send"));
                }
            } catch (e) {
                showError(root.getAttribute("data-error-send"));
            }
        });

        socket.addEventListener("close", function (event) {
            if (event.code === 1008) {
                setConnectionState("disconnected");
                showError(root.getAttribute("data-error-connection"));
                return;
            }
            if (retries < maxRetries) {
                retries += 1;
                setConnectionState("reconnecting");
                window.setTimeout(connectWebSocket, Math.min(1000 * Math.pow(2, retries - 1), 15000));
            } else {
                setConnectionState("disconnected");
                showError(root.getAttribute("data-error-connection"));
            }
        });
    }

    if (formEl && inputEl) {
        formEl.addEventListener("submit", function (event) {
            event.preventDefault();
            var text = inputEl.value.trim();
            if (!text) {
                return;
            }
            if (!socket || socket.readyState !== WebSocket.OPEN) {
                showError(root.getAttribute("data-error-connection"));
                return;
            }
            socket.send(JSON.stringify({ content: text }));
            inputEl.value = "";
        });
    }

    if (loadMoreBtn && historyUrl) {
        loadMoreBtn.addEventListener("click", function () {
            if (nextPage < 0) {
                return;
            }
            var url = historyUrl + "?consultationId=" + encodeURIComponent(consultationId) + "&page=" + nextPage;
            fetch(url, { credentials: "same-origin" })
                .then(function (resp) {
                    if (!resp.ok) {
                        throw new Error("HTTP " + resp.status);
                    }
                    return resp.json();
                })
                .then(function (pageData) {
                    if (Array.isArray(pageData.messages)) {
                        prependOlderMessages(pageData.messages);
                    }
                    if (pageData.hasMore) {
                        nextPage += 1;
                    } else {
                        nextPage = -1;
                        loadMoreBtn.classList.add("is-hidden");
                    }
                })
                .catch(function () {
                    showError(root.getAttribute("data-error-connection"));
                });
        });
    }

    if (messagesEl) {
        messagesEl.scrollTop = messagesEl.scrollHeight;
    }

    connectWebSocket();
})();
