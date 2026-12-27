<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />
<fmt:message key="consultation.titre" var="pageTitle" />

<ui:layout title="${pageTitle}" activePage="consultation">
    <section class="profile-panel">
        <h1><c:out value="${pageTitle}"/></h1>
        <p><fmt:message key="consultation.patient"/> <c:out value="${patientId}"/> -
            <a href="<c:url value='/historique/${patientId}'/>"><fmt:message key="consultation.historique"/></a></p>
        <c:if test="${not empty erreur}"><p role="alert"><c:out value="${erreur}"/></p></c:if>
        <c:if test="${saisieInvalide}"><p role="alert"><fmt:message key="consultation.saisie"/></p></c:if>
        <c:if test="${param.ok eq '1'}"><p role="status"><fmt:message key="consultation.ok"/></p></c:if>

        <c:if test="${empty consultationId}">
            <form method="post">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="action" value="consultation">
                <p><label><fmt:message key="consultation.motif"/><br>
                    <input name="motif" maxlength="500" required value="<c:out value='${param.motif}'/>"></label></p>
                <p><label><fmt:message key="consultation.examen"/><br>
                    <textarea name="examen" rows="4" maxlength="4000"><c:out value="${param.examen}"/></textarea></label></p>
                <p><label><fmt:message key="consultation.temperature"/>
                    <input name="temperature" inputmode="decimal" value="<c:out value='${param.temperature}'/>"></label></p>
                <p><label><fmt:message key="consultation.systolique"/>
                    <input name="systolique" type="number" value="<c:out value='${param.systolique}'/>"></label></p>
                <p><label><fmt:message key="consultation.diastolique"/>
                    <input name="diastolique" type="number" value="<c:out value='${param.diastolique}'/>"></label></p>
                <p><label><fmt:message key="consultation.pouls"/>
                    <input name="pouls" type="number" value="<c:out value='${param.pouls}'/>"></label></p>
                <p><label><fmt:message key="consultation.poids"/>
                    <input name="poids" inputmode="decimal" value="<c:out value='${param.poids}'/>"></label></p>
                <p><label><fmt:message key="consultation.diagnostic"/><br>
                    <select name="code" required>
                        <c:forEach var="code" items="${codes}">
                            <option value="<c:out value='${code.key}'/>" ${param.code eq code.key ? 'selected' : ''}>
                                <c:out value="${code.key} - ${code.value}"/></option>
                        </c:forEach>
                    </select></label></p>
                <button type="submit"><fmt:message key="consultation.enregistrer"/></button>
            </form>
        </c:if>

        <c:if test="${not empty consultationId}">
            <h2><fmt:message key="consultation.ordonnance"/></h2>
            <c:if test="${not empty ordonnanceId}">
                <p><a href="<c:url value='/ordonnances/${ordonnanceId}'/>"><fmt:message key="consultation.pdf"/></a></p>
            </c:if>
            <form method="post">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="action" value="ordonnance">
                <input type="hidden" name="consultation" value="<c:out value='${consultationId}'/>">
                <c:forEach begin="0" end="3" varStatus="ligne">
                    <p>
                        <label><fmt:message key="consultation.medicament"/>
                            <input name="medicament" value="<c:out value='${paramValues.medicament[ligne.index]}'/>"></label>
                        <label><fmt:message key="consultation.posologie"/>
                            <input name="posologie" value="<c:out value='${paramValues.posologie[ligne.index]}'/>"></label>
                        <label><fmt:message key="consultation.duree"/>
                            <input name="duree" type="number" min="1" value="<c:out value='${paramValues.duree[ligne.index]}'/>"></label>
                    </p>
                </c:forEach>
                <p><label><fmt:message key="consultation.justification"/><br>
                    <textarea name="justification" rows="2" maxlength="1000"><c:out value="${param.justification}"/></textarea></label></p>
                <button type="submit"><fmt:message key="consultation.prescrire"/></button>
            </form>

            <form method="post">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="action" value="analyses">
                <input type="hidden" name="consultation" value="<c:out value='${consultationId}'/>">
                <p><label><fmt:message key="consultation.analyses"/><br>
                    <textarea name="examens" rows="4" required><c:out value="${param.examens}"/></textarea></label></p>
                <button type="submit"><fmt:message key="consultation.demander"/></button>
            </form>
        </c:if>
    </section>
</ui:layout>
