<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />
<fmt:message key="rdv.titre" var="pageTitle" />
<c:set var="personnel" value="${not pageContext.request.isUserInRole('PATIENT')}"/>
<c:set var="csrf"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"></c:set>

<ui:layout title="${pageTitle}" activePage="${personnel ? 'med-planning' : 'pat-rdv'}">
    <section class="profile-panel">
        <h1><c:out value="${pageTitle}"/></h1>
        <c:if test="${not empty erreur}"><p role="alert"><c:out value="${erreur}"/></p></c:if>
        <c:if test="${saisieInvalide}"><p role="alert"><fmt:message key="rdv.saisie"/></p></c:if>
        <c:if test="${sessionExpiree}"><p role="alert"><fmt:message key="rdv.expire"/></p></c:if>
        <c:if test="${ok}"><p role="status"><fmt:message key="rdv.ok"/></p></c:if>

        <form method="post">${csrf}
            <input type="hidden" name="action" value="specialite">
            <label><fmt:message key="rdv.specialite"/>
                <select name="specialite" required>
                    <c:forEach var="s" items="${specialites}"><option><c:out value="${s}"/></option></c:forEach>
                </select></label>
            <button type="submit"><fmt:message key="rdv.continuer"/></button>
        </form>

        <c:if test="${not empty medecins}">
            <form method="post">${csrf}
                <input type="hidden" name="action" value="medecin">
                <label><fmt:message key="rdv.medecin"/>
                    <select name="medecin" required>
                        <c:forEach var="m" items="${medecins}">
                            <option value="${m.id}" ${m.id eq medecinChoisi ? 'selected' : ''}><c:out value="${m.libelle}"/></option>
                        </c:forEach>
                    </select></label>
                <label><fmt:message key="rdv.jour"/>
                    <input type="date" name="jour" required value="<c:out value='${param.jour}'/>"></label>
                <button type="submit"><fmt:message key="rdv.voir"/></button>
            </form>
        </c:if>

        <c:if test="${creneaux ne null}">
            <c:if test="${empty creneaux}"><p><fmt:message key="rdv.aucun"/></p></c:if>
            <c:if test="${not empty creneaux}">
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="confirmer">
                    <label><fmt:message key="rdv.creneau"/>
                        <select name="creneau">
                            <c:forEach var="c" items="${creneaux}"><option value="${c.id}"><c:out value="${c.libelle}"/></option></c:forEach>
                        </select></label>
                    <c:if test="${personnel}">
                        <label><fmt:message key="rdv.patient"/> <input type="number" name="patient" min="1" required></label>
                    </c:if>
                    <button type="submit"><fmt:message key="rdv.confirmer"/></button>
                </form>
            </c:if>
            <form method="post">${csrf}
                <input type="hidden" name="action" value="attente">
                <input type="hidden" name="medecin" value="${medecinChoisi}">
                <c:if test="${personnel}">
                    <label><fmt:message key="rdv.patient"/> <input type="number" name="patient" min="1" required></label>
                </c:if>
                <button type="submit"><fmt:message key="rdv.attente"/></button>
            </form>
        </c:if>

        <h2><fmt:message key="rdv.mes"/></h2>
        <c:if test="${personnel}">
            <form method="get">
                <label><fmt:message key="rdv.patient"/>
                    <input type="number" name="patient" min="1" required value="<c:out value='${param.patient}'/>"></label>
                <button type="submit"><fmt:message key="rdv.afficher"/></button>
            </form>
        </c:if>
        <ul>
            <c:forEach var="r" items="${rendezVous}">
                <li><c:out value="${r.libelle}"/>
                    <form method="post">${csrf}
                        <input type="hidden" name="id" value="${r.id}">
                        <input type="hidden" name="patient" value="<c:out value='${param.patient}'/>">
                        <button type="submit" name="action" value="presence"><fmt:message key="rdv.presence"/></button>
                        <button type="submit" name="action" value="annuler"><fmt:message key="rdv.annuler"/></button>
                    </form>
                </li>
            </c:forEach>
            <c:forEach var="p" items="${propositions}">
                <li><c:out value="${p.libelle}"/>
                    <form method="post">${csrf}
                        <input type="hidden" name="id" value="${p.id}">
                        <button type="submit" name="action" value="accepter"><fmt:message key="rdv.accepter"/></button>
                    </form>
                </li>
            </c:forEach>
        </ul>

        <c:if test="${personnel and not empty aCloturer}">
            <h2><fmt:message key="rdv.cloture"/></h2>
            <ul>
                <c:forEach var="r" items="${aCloturer}">
                    <li><c:out value="${r.libelle}"/>
                        <form method="post">${csrf}
                            <input type="hidden" name="id" value="${r.id}">
                            <input type="hidden" name="patient" value="<c:out value='${param.patient}'/>">
                            <button type="submit" name="action" value="honore"><fmt:message key="rdv.honore"/></button>
                            <button type="submit" name="action" value="absent"><fmt:message key="rdv.absent"/></button>
                        </form>
                    </li>
                </c:forEach>
            </ul>
        </c:if>

        <c:if test="${pageContext.request.isUserInRole('ADMIN')}">
            <h2><fmt:message key="rdv.ferie"/></h2>
            <form method="post">${csrf}
                <input type="hidden" name="action" value="ferie">
                <label><fmt:message key="rdv.jour"/> <input type="date" name="jour" required></label>
                <label><fmt:message key="rdv.libelle"/> <input name="libelle" required></label>
                <button type="submit"><fmt:message key="rdv.enregistrer"/></button>
            </form>
        </c:if>

        <c:if test="${pageContext.request.isUserInRole('MEDECIN')}">
            <h2><fmt:message key="rdv.conge"/></h2>
            <form method="post">${csrf}
                <input type="hidden" name="action" value="conge">
                <label><fmt:message key="rdv.debut"/> <input type="date" name="debut" required></label>
                <label><fmt:message key="rdv.fin"/> <input type="date" name="fin" required></label>
                <button type="submit"><fmt:message key="rdv.enregistrer"/></button>
            </form>
            <h2><fmt:message key="rdv.ouvrir"/></h2>
            <form method="post">${csrf}
                <input type="hidden" name="action" value="generer">
                <label><fmt:message key="rdv.jour"/> <input type="date" name="jour" required></label>
                <button type="submit"><fmt:message key="rdv.generer"/></button>
            </form>
        </c:if>
    </section>
</ui:layout>
