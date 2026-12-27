<%@ tag description="SaaS hospital layout with white collapsible sidebar, compact header, and footer" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%@ attribute name="title" required="true" rtexprvalue="true" %>
<%@ attribute name="activePage" required="false" rtexprvalue="true" %>
<%@ attribute name="extraCss" required="false" rtexprvalue="true" %>
<%@ attribute name="extraJs" required="false" rtexprvalue="true" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />

<!DOCTYPE html>
<html lang="${not empty currentLocale ? currentLocale : 'fr'}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${title}" /> — <fmt:message key="app.name" /></title>
    <link rel="stylesheet" href="<c:url value='/assets/css/app.css' />">
    <c:if test="${not empty extraCss}">
        <link rel="stylesheet" href="<c:url value='${extraCss}' />">
    </c:if>
    <script src="<c:url value='/assets/js/app.js' />" defer></script>
    <c:if test="${not empty extraJs}">
        <script src="<c:url value='${extraJs}' />" defer></script>
    </c:if>
    <link rel="stylesheet" href="<c:url value='/assets/ui/dist/workspace.css'/>">
    <script type="module" src="<c:url value='/assets/ui/dist/workspace.js'/>"></script>
</head>
<body class="app-shell">
    <div id="premium" data-context="${pageContext.request.contextPath}" data-page="<c:out value='${activePage}'/>"
         data-role="<c:out value='${primaryRole}'/>" data-user="<c:out value='${principalName}'/>"></div>
    <div id="sidebarBackdrop" class="sidebar-backdrop" aria-hidden="true"></div>

    <aside id="appSidebar" class="app-sidebar" aria-label="<fmt:message key='sidebar.title' />">
        <div class="sidebar-brand-row">
            <a href="<c:url value='/home' />" class="brand">
                <span class="brand-mark" aria-hidden="true">+</span>
                <span class="brand-text">
                    <span class="brand-name"><fmt:message key="app.name" /></span>
                    <span class="brand-tagline"><fmt:message key="app.tagline" /></span>
                </span>
            </a>
            <button type="button"
                    id="sidebarCollapse"
                    class="collapse-btn"
                    aria-label="<fmt:message key='sidebar.collapse' />"
                    title="<fmt:message key='sidebar.collapse' />"
                    aria-expanded="true">
                <ui:icon name="chevron-left" />
            </button>
        </div>

        <nav class="sidebar-nav-wrap">
            <div class="sidebar-group-label"><fmt:message key="sidebar.group.workspace" /></div>
            <ul class="sidebar-nav">
                <c:forEach var="item" items="${menuItems}">
                    <c:if test="${item.available()}">
                        <li class="sidebar-item">
                            <a href="<c:url value='${item.path()}' />"
                               class="sidebar-link ${activePage eq item.id() ? 'is-active' : ''}"
                               title="<fmt:message key='${item.labelKey()}' />">
                                <span class="sidebar-icon"><ui:icon name="${item.iconName()}" /></span>
                                <span class="sidebar-label"><fmt:message key="${item.labelKey()}" /></span>
                            </a>
                        </li>
                    </c:if>
                </c:forEach>
            </ul>

            <div class="sidebar-group-label"><fmt:message key="sidebar.group.modules" /></div>
            <ul class="sidebar-nav">
                <c:forEach var="item" items="${menuItems}">
                    <c:if test="${not item.available()}">
                        <li class="sidebar-item">
                            <span class="sidebar-link is-disabled"
                                  aria-disabled="true"
                                  title="<fmt:message key='${item.labelKey()}' />">
                                <span class="sidebar-icon"><ui:icon name="${item.iconName()}" /></span>
                                <span class="sidebar-label"><fmt:message key="${item.labelKey()}" /></span>
                                <span class="soon-pill"><fmt:message key="sidebar.badge.soon" /></span>
                            </span>
                        </li>
                    </c:if>
                </c:forEach>
            </ul>
        </nav>
    </aside>

    <div class="app-workspace">
        <header class="app-header">
            <div class="header-left">
                <button type="button"
                        id="sidebarToggle"
                        class="menu-toggle"
                        aria-label="<fmt:message key='header.menu.toggle' />"
                        aria-expanded="false"
                        aria-controls="appSidebar">
                    <span class="menu-toggle-bar"></span>
                    <span class="menu-toggle-bar"></span>
                    <span class="menu-toggle-bar"></span>
                </button>
                <div class="header-title-group">
                    <nav class="breadcrumb" aria-label="Breadcrumb">
                        <a href="<c:url value='/home' />" class="breadcrumb-link"><fmt:message key="header.breadcrumb.home" /></a>
                        <span class="breadcrumb-sep" aria-hidden="true">/</span>
                        <span class="breadcrumb-current"><c:out value="${title}" /></span>
                    </nav>
                </div>
            </div>

            <div class="header-right">
                <div id="preferences"></div>
                <nav class="lang-switch" aria-label="<fmt:message key='header.lang.label' />">
                    <a href="<c:url value='/home'><c:param name='lang' value='fr' /></c:url>"
                       class="lang-btn ${currentLocale eq 'fr' ? 'is-active' : ''}">FR</a>
                    <a href="<c:url value='/home'><c:param name='lang' value='en' /></c:url>"
                       class="lang-btn ${currentLocale eq 'en' ? 'is-active' : ''}">EN</a>
                </nav>

                <a href="<c:url value='/profil'/>" class="user-badge">
                    <div class="user-avatar" aria-hidden="true">
                        <c:out value="${not empty principalName ? principalName.substring(0, 1).toUpperCase() : 'U'}" />
                    </div>
                    <div class="user-meta">
                        <span class="user-name"><c:out value="${principalName}" /></span>
                        <span class="user-role"><fmt:message key="role.${primaryRole}" /></span>
                    </div>
                </a>
            </div>
        </header>

        <main class="app-main">
            <div class="main-container">
                <jsp:doBody />
            </div>
        </main>

        <footer class="app-footer">
            <span><fmt:message key="app.footer.rights" /></span>
            <span class="footer-sep" aria-hidden="true">·</span>
            <span><fmt:message key="app.footer.status" /></span>
        </footer>
    </div>
</body>
</html>
