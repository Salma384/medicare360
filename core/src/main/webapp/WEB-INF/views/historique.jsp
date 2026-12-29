<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><title>Historique du patient</title></head>
<body>
  <h1>Historique du patient</h1>
  <c:if test="${empty entrees}"><p>Aucun événement.</p></c:if>
  <ul>
    <c:forEach var="e" items="${entrees}">
      <li>
        <c:out value="${e.date}"/> - <c:out value="${e.type}"/> : <c:out value="${e.description}"/>
        <c:if test="${not empty e.ordonnanceId and pageContext.request.isUserInRole('MEDECIN')}">
          <a href="${pageContext.request.contextPath}/ordonnances/${e.ordonnanceId}">PDF</a>
        </c:if>
      </li>
    </c:forEach>
  </ul>
</body>
</html>
