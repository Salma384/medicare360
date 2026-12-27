<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.dashboard" />
<fmt:message key="dashboard.title" var="pageTitle" />

<ui:layout title="${pageTitle}" activePage="dashboard" extraCss="/assets/css/dashboard.css">
    <section class="dash-header">
        <div>
            <h1 class="dash-title"><fmt:message key="dashboard.title" /></h1>
            <p class="dash-subtitle"><fmt:message key="dashboard.subtitle" /></p>
            <p class="dash-meta">
                <fmt:message key="dashboard.period.label" /> :
                <strong><c:out value="${snapshot.period().startDate()}" /> → <c:out value="${snapshot.period().endDate()}" /></strong>
                · <fmt:message key="dashboard.updated.label" /> :
                <strong><c:out value="${generated}" /></strong>
                · <fmt:message key="dashboard.cache.ttl" /> :
                <c:out value="${cacheTtlSeconds}" /> <fmt:message key="dashboard.cache.unit" />
            </p>
        </div>
    </section>
    <form id="filters" method="get" class="dash-card">
        <label><fmt:message key="dashboard.clinic"/>
            <input name="clinic" type="number" min="1" value="<c:out value='${snapshot.period().clinic()}'/>">
        </label>
        <label><fmt:message key="dashboard.service"/>
            <input name="service" type="text" maxlength="60" value="<c:out value='${snapshot.period().service()}'/>">
        </label>
        <label><fmt:message key="dashboard.doctor"/>
            <input name="doctor" type="number" min="1" value="<c:out value='${snapshot.period().doctor()}'/>">
        </label>
        <label><fmt:message key="dashboard.start"/>
            <input name="start" type="date" required value="<c:out value='${snapshot.period().startDate()}'/>">
        </label>
        <label><fmt:message key="dashboard.end"/>
            <input name="end" type="date" required value="<c:out value='${snapshot.period().endDate()}'/>">
        </label>
        <button class="dash-btn" name="refresh" value="true"><fmt:message key="dashboard.action.refresh"/></button>
        <button class="dash-btn" name="export" value="pdf">PDF</button>
        <button class="dash-btn" name="export" value="xlsx">Excel</button>
        <output hidden><fmt:message key="dashboard.error"/></output>
    </form>
    <div id="charts"></div>
    <div class="fallback-charts">
        <c:if test="${snapshot.occupancy().status() eq 'AVAILABLE'}">
            <details open><summary><fmt:message key="dashboard.kpi.occupancy.title"/></summary>
                <meter min="0" max="100" value="${snapshot.occupancy().occupancyRatePercent()}"></meter>
                ${snapshot.occupancy().occupancyRatePercent()} %
            </details>
        </c:if>
        <c:if test="${not empty snapshot.topDiagnostics().top10()}">
            <details open><summary><fmt:message key="dashboard.kpi.diagnostics.title"/></summary>
            <c:forEach items="${snapshot.topDiagnostics().top10()}" var="row">
                <div><c:out value="${row.cim10Code()}"/> <meter max="${snapshot.topDiagnostics().top10()[0].count()}" value="${row.count()}"></meter> ${row.count()}</div>
            </c:forEach></details>
        </c:if>
    </div>

    <div class="dash-grid">
        <%-- 1. Taux d'occupation des agendas --%>
        <article class="dash-card">
            <h2 class="dash-card-title"><fmt:message key="dashboard.kpi.occupancy.title" /></h2>
            <c:choose>
                <c:when test="${snapshot.occupancy().status() eq 'AVAILABLE'}">
                    <div class="dash-kpi-value"><c:out value="${snapshot.occupancy().occupancyRatePercent()}" /> %</div>
                    <p class="dash-kpi-detail">
                        <fmt:message key="dashboard.kpi.occupancy.detail" /> :
                        <c:out value="${snapshot.occupancy().bookedSlots()}" /> / <c:out value="${snapshot.occupancy().availableSlots()}" />
                    </p>
                </c:when>
                <c:otherwise>
                    <p class="dash-state dash-state-${snapshot.occupancy().status()}">
                        <fmt:message key="${snapshot.occupancy().messageKey()}" />
                    </p>
                </c:otherwise>
            </c:choose>
        </article>

        <%-- 2. Nombre de consultations --%>
        <article class="dash-card">
            <h2 class="dash-card-title"><fmt:message key="dashboard.kpi.consultations.title" /></h2>
            <c:choose>
                <c:when test="${snapshot.consultations().status() eq 'AVAILABLE'}">
                    <div class="dash-kpi-value"><c:out value="${snapshot.consultations().totalConsultations()}" /></div>
                    <c:choose>
                        <c:when test="${empty snapshot.consultations().countByStatus()}">
                            <p class="dash-kpi-detail"><fmt:message key="dashboard.kpi.consultations.empty" /></p>
                        </c:when>
                        <c:otherwise>
                            <ul class="dash-list">
                                <c:forEach var="entry" items="${snapshot.consultations().countByStatus()}">
                                    <li><span><c:out value="${entry.key}" /></span><strong><c:out value="${entry.value}" /></strong></li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </c:when>
                <c:otherwise>
                    <p class="dash-state dash-state-${snapshot.consultations().status()}">
                        <fmt:message key="${snapshot.consultations().messageKey()}" />
                    </p>
                </c:otherwise>
            </c:choose>
        </article>

        <%-- 3. Chiffre d'affaires --%>
        <article class="dash-card">
            <h2 class="dash-card-title"><fmt:message key="dashboard.kpi.revenue.title" /></h2>
            <c:choose>
                <c:when test="${snapshot.revenue().status() eq 'AVAILABLE'}">
                    <div class="dash-kpi-value">
                        <c:out value="${snapshot.revenue().totalAmount()}" /> <c:out value="${snapshot.revenue().currency()}" />
                    </div>
                    <p class="dash-kpi-detail">
                        <fmt:message key="dashboard.kpi.revenue.basis.${snapshot.revenue().basisType()}" />
                    </p>
                </c:when>
                <c:otherwise>
                    <p class="dash-state dash-state-${snapshot.revenue().status()}">
                        <fmt:message key="${snapshot.revenue().messageKey()}" />
                    </p>
                </c:otherwise>
            </c:choose>
        </article>

        <%-- 4. Top 10 diagnostics CIM-10 --%>
        <article class="dash-card dash-card-wide">
            <h2 class="dash-card-title"><fmt:message key="dashboard.kpi.diagnostics.title" /></h2>
            <c:choose>
                <c:when test="${snapshot.topDiagnostics().status() eq 'AVAILABLE'}">
                    <c:choose>
                        <c:when test="${empty snapshot.topDiagnostics().top10()}">
                            <p class="dash-kpi-detail"><fmt:message key="dashboard.kpi.diagnostics.empty" /></p>
                        </c:when>
                        <c:otherwise>
                            <ul class="dash-list">
                                <c:forEach var="diag" items="${snapshot.topDiagnostics().top10()}">
                                    <li>
                                        <span><strong><c:out value="${diag.cim10Code()}" /></strong> — <c:out value="${diag.label()}" /></span>
                                        <strong><c:out value="${diag.count()}" /></strong>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </c:when>
                <c:otherwise>
                    <p class="dash-state dash-state-${snapshot.topDiagnostics().status()}">
                        <fmt:message key="${snapshot.topDiagnostics().messageKey()}" />
                    </p>
                </c:otherwise>
            </c:choose>
        </article>

        <%-- 5. Ruptures de stock pharmacie --%>
        <article id="stock-details" class="dash-card dash-card-wide">
            <h2 class="dash-card-title"><fmt:message key="dashboard.kpi.stockouts.title" /></h2>
            <c:choose>
                <c:when test="${snapshot.stockOuts().status() eq 'AVAILABLE'}">
                    <div class="dash-kpi-value"><c:out value="${snapshot.stockOuts().totalOutOfStock()}" /></div>
                    <c:choose>
                        <c:when test="${empty snapshot.stockOuts().items()}">
                            <p class="dash-kpi-detail"><fmt:message key="dashboard.kpi.stockouts.empty" /></p>
                        </c:when>
                        <c:otherwise>
                            <ul class="dash-list">
                                <c:forEach var="item" items="${snapshot.stockOuts().items()}">
                                    <li>
                                        <span><c:out value="${item.medicationName()}" /> (<c:out value="${item.medicationCode()}" />)</span>
                                        <strong><c:out value="${item.currentStock()}" /> / <c:out value="${item.threshold()}" /></strong>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </c:when>
                <c:otherwise>
                    <p class="dash-state dash-state-${snapshot.stockOuts().status()}">
                        <fmt:message key="${snapshot.stockOuts().messageKey()}" />
                    </p>
                </c:otherwise>
            </c:choose>
        </article>
    </div>
    <script defer src="<c:url value='/assets/js/dashboard.js'/>"></script>
</ui:layout>
