<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Cliniques et services</title></head>
<body>
  <h1>Cliniques et services</h1>
  <ul>
    <c:forEach var="s" items="${services}">
      <li><c:out value="${s.clinique.nom}"/> : <c:out value="${s.nom}"/></li>
    </c:forEach>
  </ul>
  <h2>Ajouter une clinique</h2>
  <form method="post">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <label for="nom">Nom</label> <input id="nom" name="nom" required>
    <label for="ville">Ville</label> <input id="ville" name="ville" required>
    <button type="submit">Ajouter</button>
  </form>
  <h2>Ajouter un service</h2>
  <form method="post">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <label for="clinique">Clinique</label>
    <select id="clinique" name="clinique">
      <c:forEach var="k" items="${cliniques}">
        <option value="${k.id}"><c:out value="${k.nom}"/></option>
      </c:forEach>
    </select>
    <label for="service">Service</label> <input id="service" name="nom" required>
    <button type="submit">Ajouter</button>
  </form>
</body>
</html>
