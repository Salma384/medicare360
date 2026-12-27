<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.chat" />
<fmt:message key="chat.title" var="pageTitle" />

<ui:layout title="${pageTitle}" activePage="teleconsultation-chat" extraCss="/assets/css/chat.css" extraJs="/assets/js/chat.js">
    <div id="chatRoot"
         class="chat-main"
         data-consultation-id="<c:out value='${not empty chatSession ? chatSession.consultationId() : ""}' />"
         data-current-user-id="<c:out value='${userId}' />"
         data-active="${not empty chatSession and chatSession.active()}"
         data-ws-path="<c:url value='/ws/teleconsultation/chat/' />"
         data-history-url="<c:url value='/teleconsultation/chat/historique' />"
         data-next-page="${not empty historyPage and historyPage.hasMore() ? historyPage.page() + 1 : -1}"
         data-status-connecting="<fmt:message key='chat.status.connecting' />"
         data-status-connected="<fmt:message key='chat.status.connected' />"
         data-status-reconnecting="<fmt:message key='chat.status.reconnecting' />"
         data-status-disconnected="<fmt:message key='chat.status.disconnected' />"
         data-error-connection="<fmt:message key='chat.error.connection' />"
         data-error-send="<fmt:message key='chat.error.send' />"
         data-role-medecin="<fmt:message key='chat.role.MEDECIN' />"
         data-role-patient="<fmt:message key='chat.role.PATIENT' />">

        <div class="chat-top-bar">
            <div>
                <h1 class="chat-title"><fmt:message key="chat.title" /></h1>
                <p class="chat-subtitle"><fmt:message key="chat.subtitle" /></p>
            </div>
            <div class="chat-lang">
                <a href="<c:url value='/teleconsultation/chat'><c:param name='lang' value='fr' /><c:if test='${not empty chatSession}'><c:param name='consultationId' value='${chatSession.consultationId()}' /></c:if></c:url>"
                   class="chat-lang-btn ${currentLocale eq 'fr' ? 'is-active' : ''}">FR</a>
                <a href="<c:url value='/teleconsultation/chat'><c:param name='lang' value='en' /><c:if test='${not empty chatSession}'><c:param name='consultationId' value='${chatSession.consultationId()}' /></c:if></c:url>"
                   class="chat-lang-btn ${currentLocale eq 'en' ? 'is-active' : ''}">EN</a>
            </div>
        </div>

        <c:if test="${not empty errorKey}">
            <div class="chat-alert chat-alert-error" role="alert">
                <fmt:message key="${errorKey}" />
            </div>
        </c:if>

        <c:if test="${not empty chatSession}">
            <section class="chat-card">
                <div class="chat-session-bar">
                    <div>
                        <div class="chat-interlocutor">
                            <fmt:message key="chat.interlocutor" /> :
                            <strong><c:out value="${interlocutorName}" /></strong>
                        </div>
                        <div class="chat-meta">
                            <fmt:message key="chat.consultation" /> :
                            <c:out value="${chatSession.consultationId()}" />
                        </div>
                    </div>
                    <span id="chatConnectionBadge" class="chat-conn chat-conn-connecting">
                        <fmt:message key="chat.status.connecting" />
                    </span>
                </div>

                <div id="chatErrorBanner" class="chat-alert chat-alert-error is-hidden" role="alert"></div>

                <c:if test="${not chatSession.active()}">
                    <div class="chat-alert chat-alert-info" role="status">
                        <fmt:message key="chat.inactive.notice" />
                    </div>
                </c:if>

                <c:if test="${historyPage.hasMore()}">
                    <div class="chat-load-more-wrap">
                        <button type="button" id="chatLoadMoreBtn" class="chat-btn chat-btn-secondary">
                            <fmt:message key="chat.history.load_more" />
                        </button>
                    </div>
                </c:if>

                <div id="chatMessages" class="chat-messages" aria-live="polite">
                    <c:choose>
                        <c:when test="${empty historyPage.messages()}">
                            <p id="chatEmptyState" class="chat-empty"><fmt:message key="chat.history.empty" /></p>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="msg" items="${historyPage.messages()}">
                                <article class="chat-bubble ${msg.senderId() eq userId ? 'is-own' : 'is-peer'}" data-msg-id="<c:out value='${msg.id()}' />">
                                    <div class="chat-bubble-meta">
                                        <strong><c:out value="${msg.senderId()}" /></strong>
                                        <span>(<fmt:message key="chat.role.${msg.senderRole()}" />)</span>
                                        <span>· <c:out value="${msg.sentAt()}" /></span>
                                    </div>
                                    <p class="chat-bubble-text"><c:out value="${msg.content()}" /></p>
                                </article>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </div>

                <form id="chatForm" class="chat-form">
                    <input type="text"
                           id="chatInput"
                           class="chat-input"
                           maxlength="1000"
                           placeholder="<fmt:message key='chat.input.placeholder' />"
                           <c:if test="${not chatSession.active()}">disabled</c:if>>
                    <button type="submit"
                            id="chatSendBtn"
                            class="chat-btn chat-btn-primary"
                            <c:if test="${not chatSession.active()}">disabled</c:if>>
                        <fmt:message key="chat.input.send" />
                    </button>
                </form>
            </section>
        </c:if>
    </div>
</ui:layout>
