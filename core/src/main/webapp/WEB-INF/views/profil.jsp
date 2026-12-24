<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Profil</title></head>
<body>
  <p>Utilisateur : <c:out value="${utilisateur}"/></p>
  <p>Rôles : <c:out value="${roles}"/></p>
  <form method="post" action="${pageContext.request.contextPath}/logout">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <button type="submit">Se déconnecter</button>
  </form>
</body>
</html>
