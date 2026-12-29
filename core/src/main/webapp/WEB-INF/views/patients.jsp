<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.messages" />
<fmt:message key="patients.titre" var="pageTitle" />
<c:set var="medecin" value="${pageContext.request.isUserInRole('MEDECIN')}"/>
<c:set var="admin" value="${pageContext.request.isUserInRole('ADMIN')}"/>
<c:set var="csrf"><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"></c:set>

<ui:layout title="${pageTitle}" activePage="med-patients">
    <section class="profile-panel">
        <h1><c:out value="${pageTitle}"/></h1>
        <c:if test="${not empty erreur}"><p role="alert"><c:out value="${erreur}"/></p></c:if>
        <c:if test="${saisieInvalide}"><p role="alert"><fmt:message key="patients.saisie"/></p></c:if>
        <c:if test="${param.ok eq '1'}"><p role="status"><fmt:message key="patients.ok"/></p></c:if>

        <form method="get">
            <label><fmt:message key="patients.nom"/> <input name="nom" value="<c:out value='${param.nom}'/>"></label>
            <label><fmt:message key="patients.cin"/> <input name="cin" value="<c:out value='${param.cin}'/>"></label>
            <label><fmt:message key="patients.naissance"/> <input type="date" name="naissance" value="<c:out value='${param.naissance}'/>"></label>
            <label><fmt:message key="patients.medecin"/>
                <select name="medecin"><option value="">-</option>
                    <c:forEach var="m" items="${medecins}"><option value="${m.id}" ${param.medecin eq m.id ? 'selected' : ''}><c:out value="${m.libelle}"/></option></c:forEach>
                </select></label>
            <c:if test="${not admin}">
                <label><fmt:message key="patients.pathologie"/> <input name="pathologie" value="<c:out value='${param.pathologie}'/>"></label>
            </c:if>
            <button type="submit"><fmt:message key="patients.rechercher"/></button>
        </form>
        <c:if test="${admin or medecin}">
            <p><a href="<c:url value='/patients?nouveau=1'/>"><fmt:message key="patients.nouveau"/></a></p>
        </c:if>

        <c:if test="${resultats ne null}">
            <c:if test="${empty resultats}"><p><fmt:message key="patients.aucun"/></p></c:if>
            <ul>
                <c:forEach var="p" items="${resultats}">
                    <li><a href="<c:url value='/patients?id=${p.id}'/>"><c:out value="${p.nom} ${p.prenom} - ${p.cin}"/></a></li>
                </c:forEach>
            </ul>
            <c:if test="${encore}">
                <c:url var="suivante" value="/patients">
                    <c:param name="nom" value="${param.nom}"/>
                    <c:param name="cin" value="${param.cin}"/>
                    <c:param name="naissance" value="${param.naissance}"/>
                    <c:param name="medecin" value="${param.medecin}"/>
                    <c:param name="pathologie" value="${param.pathologie}"/>
                    <c:param name="page" value="${page + 1}"/>
                </c:url>
                <p><a href="<c:out value='${suivante}'/>"><fmt:message key="patients.suivant"/></a></p>
            </c:if>
        </c:if>

        <c:if test="${(patient ne null or nouveau) and (admin or medecin)}">
            <form method="post">${csrf}
                <input type="hidden" name="action" value="${patient ne null ? 'modifier' : 'creer'}">
                <c:if test="${patient ne null}">
                    <input type="hidden" name="id" value="${patient.id}">
                    <input type="hidden" name="version" value="${patient.version}">
                </c:if>
                <p><label><fmt:message key="patients.cin"/> <input name="cin" required maxlength="20" value="<c:out value='${patient.cin}'/>"></label></p>
                <p><label><fmt:message key="patients.nom"/> <input name="nom" required value="<c:out value='${patient.nom}'/>"></label></p>
                <p><label><fmt:message key="patients.prenom"/> <input name="prenom" required value="<c:out value='${patient.prenom}'/>"></label></p>
                <p><label><fmt:message key="patients.naissance"/> <input type="date" name="dateNaissance" required value="<c:out value='${patient.dateNaissance}'/>"></label></p>
                <p><label><fmt:message key="patients.telephone"/> <input name="telephone" value="<c:out value='${patient.telephone}'/>"></label></p>
                <p><label><fmt:message key="patients.email"/> <input type="email" name="email" value="<c:out value='${patient.email}'/>"></label></p>
                <p><label><fmt:message key="patients.adresse"/> <input name="adresse" value="<c:out value='${patient.adresse}'/>"></label></p>
                <p><label><fmt:message key="patients.mutuelle"/> <input name="mutuelle" value="<c:out value='${patient.mutuelle}'/>"></label></p>
                <p><label><fmt:message key="patients.adherent"/> <input name="numeroAdherent" value="<c:out value='${patient.numeroAdherent}'/>"></label></p>
                <button type="submit"><fmt:message key="patients.enregistrer"/></button>
            </form>
        </c:if>

        <c:if test="${patient ne null}">
            <h2><c:out value="${patient.nom} ${patient.prenom}"/></h2>
            <c:if test="${not admin}">
                <p>
                    <a href="<c:url value='/dossiers/${patient.id}'/>"><fmt:message key="patients.dossier"/></a> |
                    <a href="<c:url value='/historique/${patient.id}'/>"><fmt:message key="patients.historique"/></a> |
                    <a href="<c:url value='/pieces/${patient.id}'/>"><fmt:message key="patients.pieces"/></a>
                    <c:if test="${medecin}"> | <a href="<c:url value='/consultations/${patient.id}'/>"><fmt:message key="patients.consultation"/></a></c:if>
                </p>
            </c:if>
            <c:if test="${admin or medecin}">
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="archiver">
                    <input type="hidden" name="id" value="${patient.id}">
                    <button type="submit"><fmt:message key="patients.archiver"/></button>
                </form>
            </c:if>
            <c:if test="${admin}">
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="affecter">
                    <input type="hidden" name="id" value="${patient.id}">
                    <label><fmt:message key="patients.medecin"/>
                        <select name="medecin"><c:forEach var="m" items="${medecins}"><option value="${m.id}"><c:out value="${m.libelle}"/></option></c:forEach></select></label>
                    <button type="submit"><fmt:message key="patients.affecter"/></button>
                </form>
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="service">
                    <input type="hidden" name="id" value="${patient.id}">
                    <label><fmt:message key="patients.service"/> <input name="service" required></label>
                    <button type="submit"><fmt:message key="patients.affecterService"/></button>
                </form>
            </c:if>
            <c:if test="${medecin}">
                <h2><fmt:message key="patients.hospitalisation"/></h2>
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="hospitaliser">
                    <input type="hidden" name="id" value="${patient.id}">
                    <label><fmt:message key="patients.entree"/> <input type="date" name="entree" required></label>
                    <label><fmt:message key="patients.sortie"/> <input type="date" name="sortie"></label>
                    <label><fmt:message key="patients.motif"/> <input name="motif" required></label>
                    <button type="submit"><fmt:message key="patients.enregistrer"/></button>
                </form>
                <h2><fmt:message key="patients.completer"/></h2>
                <form method="post">${csrf}
                    <input type="hidden" name="action" value="dossier">
                    <input type="hidden" name="id" value="${patient.id}">
                    <label><fmt:message key="patients.completer"/>
                    <select name="type">
                        <option value="groupe"><fmt:message key="patients.groupe"/></option>
                        <option value="antecedent"><fmt:message key="patients.antecedent"/></option>
                        <option value="allergie"><fmt:message key="patients.allergie"/></option>
                        <option value="traitement"><fmt:message key="patients.traitement"/></option>
                        <option value="pathologie"><fmt:message key="patients.codePathologie"/></option>
                    </select></label>
                    <label><fmt:message key="patients.valeur"/> <input name="valeur" required></label>
                    <button type="submit"><fmt:message key="patients.ajouter"/></button>
                </form>
            </c:if>
        </c:if>
    </section>
</ui:layout>
