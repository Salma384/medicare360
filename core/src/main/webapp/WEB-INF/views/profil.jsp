<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />
<fmt:message key="nav.profil" var="pageTitle" />

<ui:layout title="${pageTitle}" activePage="profil">
    <section class="profile-panel">
        <h1><c:out value="${pageTitle}"/></h1>
        <h2><c:out value="${utilisateur}"/></h2>
        <c:forEach var="role" items="${roles}"><p><fmt:message key="role.${role}"/></p></c:forEach>
        <form method="post" action="<c:url value='/logout'/>">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <button type="submit">${currentLocale eq 'en' ? 'Sign out' : 'Se déconnecter'}</button>
        </form>
    </section>
</ui:layout>
