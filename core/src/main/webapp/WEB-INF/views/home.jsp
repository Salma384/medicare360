<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />
<fmt:message key="home.title" var="pageTitle" />

<ui:layout title="${pageTitle}" activePage="home">
    <section class="page-intro">
        <div class="page-intro-text">
            <h1 class="page-heading"><fmt:message key="home.greeting.${primaryRole}" /></h1>
            <p class="page-subtitle"><fmt:message key="home.welcome.subtitle" /></p>
        </div>
    </section>

    <section class="section-block">
        <div class="section-header">
            <h2 class="section-title"><fmt:message key="home.modules.title" /></h2>
            <p class="section-subtitle"><fmt:message key="home.modules.subtitle" /></p>
        </div>

        <div class="module-grid">
            <c:forEach var="item" items="${menuItems}">
                <article class="module-card ${item.available ? 'is-available' : 'is-upcoming'}">
                    <div class="module-card-top">
                        <span class="module-icon-box"><ui:icon name="${item.iconName}" /></span>
                        <c:if test="${not item.available}">
                            <span class="soon-pill"><fmt:message key="sidebar.badge.soon" /></span>
                        </c:if>
                    </div>
                    <div class="module-body">
                        <h3 class="module-title"><fmt:message key="${item.labelKey}" /></h3>
                        <p class="module-desc"><fmt:message key="${item.descriptionKey}" /></p>
                    </div>
                    <div class="module-footer">
                        <c:choose>
                            <c:when test="${item.available}">
                                <a href="<c:url value='${item.path}' />" class="module-link">
                                    <span><fmt:message key="home.modules.action.open" /></span>
                                    <ui:icon name="arrow-right" />
                                </a>
                            </c:when>
                            <c:otherwise>
                                <span class="module-status-muted" aria-disabled="true">
                                    <fmt:message key="home.modules.action.soon" />
                                </span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </article>
            </c:forEach>
        </div>
    </section>

    <section class="workspace-slot">
        <div class="slot-icon">
            <ui:icon name="bell" />
        </div>
        <div class="slot-content">
            <div class="slot-header">
                <h2 class="slot-title"><fmt:message key="home.future.title" /></h2>
                <span class="soon-pill"><fmt:message key="home.future.badge" /></span>
            </div>
            <p class="slot-desc"><fmt:message key="home.future.desc" /></p>
        </div>
    </section>
</ui:layout>
