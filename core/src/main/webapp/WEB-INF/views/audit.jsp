<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Journal d'audit</title></head>
<body>
  <h1>Journal d'audit</h1>
  <form method="post" action="${pageContext.request.contextPath}/logout">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <button type="submit">Se déconnecter</button>
  </form>
  <p><a href="${pageContext.request.contextPath}/admin/audit/export">Exporter en CSV</a></p>
  <table border="1">
    <tr><th>Date (UTC)</th><th>Utilisateur</th><th>Action</th><th>Entité</th><th>ID</th><th>IP</th></tr>
    <c:forEach var="j" items="${lignes}">
      <tr>
        <td><c:out value="${j.dateAction}"/></td>
        <td><c:out value="${j.utilisateur}"/></td>
        <td><c:out value="${j.action}"/></td>
        <td><c:out value="${j.entite}"/></td>
        <td><c:out value="${j.entiteId}"/></td>
        <td><c:out value="${j.adresseIp}"/></td>
      </tr>
    </c:forEach>
  </table>
  <p>
    <c:if test="${page > 0}"><a href="?page=${page - 1}">Précédent</a></c:if>
    <a href="?page=${page + 1}">Suivant</a>
  </p>
</body>
</html>
