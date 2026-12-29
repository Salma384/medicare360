<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Pièces jointes</title></head>
<body>
  <h1>Pièces jointes</h1>
  <ul>
    <c:forEach var="p" items="${pieces}">
      <li><a href="?piece=${p.id}"><c:out value="${p.nomOriginal}"/></a></li>
    </c:forEach>
  </ul>
  <form method="post" enctype="multipart/form-data">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <label for="fichier">Fichier (PDF, JPG, PNG, 10 Mo maximum)</label>
    <input id="fichier" name="fichier" type="file" accept=".pdf,.jpg,.jpeg,.png" required>
    <button type="submit">Ajouter</button>
  </form>
</body>
</html>
