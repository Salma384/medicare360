<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Dossier médical</title></head>
<body>
  <h1>Dossier médical</h1>
  <p><c:out value="${dossier}"/></p>
  <h2>Déléguer l'accès</h2>
  <form method="post">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <label for="confrere">Confrère</label>
    <input id="confrere" name="confrere" placeholder="Login du confrère" required>
    <label for="jours">Jours</label>
    <input id="jours" name="jours" type="number" min="1" max="30" value="7" required>
    <button type="submit">Déléguer</button>
  </form>
</body>
</html>
