<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Utilisateurs et rôles</title></head>
<body>
  <h1>Utilisateurs et rôles</h1>
  <c:if test="${not empty erreur}"><p role="alert"><c:out value="${erreur}"/></p></c:if>
  <form method="get">
    <label for="recherche">Rechercher</label>
    <input id="recherche" name="recherche" value="<c:out value='${param.recherche}'/>">
    <button type="submit">OK</button>
  </form>
  <p>50 comptes affichés au maximum.</p>
  <table>
    <tr><th>Identifiant</th><th>Rôle</th><th>État</th></tr>
    <c:forEach var="u" items="${utilisateurs}">
      <tr>
        <td><c:out value="${u.identifiant}"/></td>
        <td>
          <form method="post">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="action" value="role">
            <input type="hidden" name="id" value="<c:out value='${u.id}'/>">
            <select name="role" aria-label="Rôle">
              <c:forEach var="r" items="${roles}">
                <option value="${r}" ${r == u.role ? 'selected' : ''}>${r}</option>
              </c:forEach>
            </select>
            <button type="submit">Changer</button>
          </form>
        </td>
        <td>
          <form method="post">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="action" value="${u.actif ? 'desactiver' : 'activer'}">
            <input type="hidden" name="id" value="<c:out value='${u.id}'/>">
            ${u.actif ? 'Actif' : 'Désactivé'}
            <button type="submit">${u.actif ? 'Désactiver' : 'Activer'}</button>
          </form>
        </td>
      </tr>
    </c:forEach>
  </table>
  <h2>Créer un compte</h2>
  <form method="post">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <input type="hidden" name="action" value="creer">
    <label for="identifiant">Identifiant</label> <input id="identifiant" name="identifiant" required>
    <label for="prenom">Prénom</label> <input id="prenom" name="prenom" required>
    <label for="nom">Nom</label> <input id="nom" name="nom" required>
    <label for="email">Email</label> <input id="email" name="email" type="email" required>
    <label for="motDePasse">Mot de passe temporaire</label>
    <input id="motDePasse" name="motDePasse" type="password" minlength="12" required>
    <label for="role">Rôle</label>
    <select id="role" name="role">
      <c:forEach var="r" items="${roles}"><option value="${r}">${r}</option></c:forEach>
    </select>
    <label for="affectation">Service (infirmier) ou spécialité (médecin)</label>
    <input id="affectation" name="affectation">
    <button type="submit">Créer</button>
  </form>
</body>
</html>
