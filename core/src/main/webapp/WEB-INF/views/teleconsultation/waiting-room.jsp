<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<fmt:setLocale value="${not empty currentLocale ? currentLocale : 'fr'}" />
<fmt:setBundle basename="i18n.waiting_room" />

<!DOCTYPE html>
<html lang="${not empty currentLocale ? currentLocale : 'fr'}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><fmt:message key="waiting.title" /> — MediCare 360</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/waiting-room.css' />">
    <script src="<c:url value='/assets/js/waiting-room.js' />" defer></script>
    <link rel="stylesheet" href="<c:url value='/assets/ui/dist/workspace.css'/>">
    <script type="module" src="<c:url value='/assets/ui/dist/workspace.js'/>"></script>
</head>
<body class="waiting">
    <div id="premium" data-context="${pageContext.request.contextPath}" data-page="waiting" data-role="PATIENT" data-user="<c:out value='${patientId}'/>"></div>
    <header class="wr-header">
        <div class="wr-header-inner">
            <div class="wr-brand">
                <span class="wr-brand-mark" aria-hidden="true">+</span>
                <div>
                    <h1 class="wr-title"><fmt:message key="waiting.title" /></h1>
                    <p class="wr-subtitle"><fmt:message key="waiting.subtitle" /></p>
                </div>
            </div>
            <div class="wr-header-actions">
                <div id="preferences"></div>
                <nav class="wr-lang" aria-label="Language">
                    <a href="<c:url value='/teleconsultation/attente'><c:param name='lang' value='fr' /><c:if test='${not empty selectedRdvId}'><c:param name='rdvId' value='${selectedRdvId}' /></c:if></c:url>"
                       class="wr-lang-btn ${currentLocale eq 'fr' ? 'is-active' : ''}">FR</a>
                    <a href="<c:url value='/teleconsultation/attente'><c:param name='lang' value='en' /><c:if test='${not empty selectedRdvId}'><c:param name='rdvId' value='${selectedRdvId}' /></c:if></c:url>"
                       class="wr-lang-btn ${currentLocale eq 'en' ? 'is-active' : ''}">EN</a>
                </nav>
                <span class="wr-user"><c:out value="${patientId}" /></span>
                <a href="<c:url value='/profil' />" class="wr-link-btn"><fmt:message key="waiting.back.profil" /></a>
            </div>
        </div>
    </header>

    <main id="waitingRoomRoot"
          class="wr-main"
          data-status-url="<c:url value='/teleconsultation/attente/statut' />"
          data-rdv-id="<c:out value='${not empty positionInfo ? positionInfo.rendezVousId() : ""}' />"
          data-label-en-attente="<fmt:message key='waiting.status.EN_ATTENTE' />"
          data-label-medecin-pret="<fmt:message key='waiting.status.MEDECIN_PRET' />"
          data-label-en-cours="<fmt:message key='waiting.status.EN_COURS' />"
          data-label-terminee="<fmt:message key='waiting.status.TERMINEE' />"
          data-label-annulee="<fmt:message key='waiting.status.ANNULEE' />"
          data-error-network="<fmt:message key='waiting.error.network' />">

        <h1><fmt:message key="waiting.title"/></h1>
        <p><fmt:message key="waiting.subtitle"/></p>
        <c:if test="${not empty flashKey}">
            <div class="wr-alert wr-alert-success" role="status">
                <fmt:message key="${flashKey}" />
            </div>
        </c:if>

        <c:if test="${not empty errorKey}">
            <div class="wr-alert wr-alert-error" role="alert">
                <fmt:message key="${errorKey}" />
            </div>
        </c:if>

        <div id="wrNetworkError" class="wr-alert wr-alert-error is-hidden" role="alert"></div>

        <c:choose>
            <c:when test="${not empty positionInfo}">
                <div id="doctorReadyBanner"
                     class="wr-alert wr-alert-ready ${positionInfo.statut() eq 'MEDECIN_PRET' ? '' : 'is-hidden'}"
                     role="status">
                    <fmt:message key="waiting.doctor_ready.banner" />
                </div>

                <section class="wr-card queue">
                    <div class="wr-card-header">
                        <div>
                            <h2 class="wr-card-title"><fmt:message key="waiting.appointment.title" /></h2>
                            <p class="wr-meta">
                                <fmt:message key="waiting.appointment.id" /> :
                                <strong><c:out value="${positionInfo.rendezVousId()}" /></strong>
                                · <fmt:message key="waiting.appointment.doctor" /> :
                                <strong><c:out value="${positionInfo.medecinNom()}" /></strong>
                                (<c:out value="${positionInfo.specialite()}" />)
                            </p>
                        </div>
                        <span id="wrStatusBadge" class="wr-status wr-status-${positionInfo.statut().code}">
                            <fmt:message key="waiting.status.${positionInfo.statut()}" />
                        </span>
                    </div>

                    <div class="wr-metrics">
                        <div class="wr-metric">
                            <span class="wr-metric-label"><fmt:message key="waiting.position.label" /></span>
                            <span id="wrPositionValue" class="wr-metric-value">
                                <c:out value="${positionInfo.position() > 0 ? positionInfo.position() : '-'}" />
                            </span>
                        </div>
                        <div class="wr-metric">
                            <span class="wr-metric-label"><fmt:message key="waiting.ahead.label" /></span>
                            <span id="wrAheadValue" class="wr-metric-value">
                                <c:out value="${positionInfo.position() > 0 ? positionInfo.patientsDevant() : '-'}" />
                            </span>
                        </div>
                        <div class="wr-metric">
                            <span class="wr-metric-label"><fmt:message key="waiting.estimate.label" /></span>
                            <span class="wr-metric-value">
                                <span id="wrEstimateValue"><c:out value="${positionInfo.tempsAttenteEstimeMinutes()}" /></span>
                                <span class="wr-metric-unit"><fmt:message key="waiting.estimate.unit" /></span>
                            </span>
                        </div>
                    </div>

                    <ol class="progress-steps">
                        <li><fmt:message key="waiting.status.EN_ATTENTE"/></li>
                        <li><fmt:message key="waiting.status.MEDECIN_PRET"/></li>
                        <li><fmt:message key="waiting.status.EN_COURS"/></li>
                    </ol>
                    <div class="wr-footer-row">
                        <div class="wr-sync-info">
                            <span id="wrLoading" class="wr-loading is-hidden"><fmt:message key="waiting.loading" /></span>
                            <span class="wr-updated">
                                <fmt:message key="waiting.updated.label" /> :
                                <span id="wrUpdatedAt"><c:out value="${positionInfo.derniereMiseAJour()}" /></span>
                            </span>
                        </div>

                        <div class="wr-actions">
                            <button type="button" id="wrRefreshBtn" class="wr-btn wr-btn-secondary">
                                <fmt:message key="waiting.action.refresh" />
                            </button>

                            <c:if test="${positionInfo.statut() eq 'EN_ATTENTE' or positionInfo.statut() eq 'MEDECIN_PRET'}">
                                <form method="post" action="<c:url value='/teleconsultation/attente' />" class="wr-inline-form">
                                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">
                                    <input type="hidden" name="action" value="leave">
                                    <input type="hidden" name="rdvId" value="<c:out value='${positionInfo.rendezVousId()}' />">
                                    <button type="submit" class="wr-btn wr-btn-danger">
                                        <fmt:message key="waiting.action.leave" />
                                    </button>
                                </form>
                            </c:if>
                        </div>
                    </div>
                </section>

                <section id="f29IntegrationSlot"
                         class="wr-card wr-f29-slot ${positionInfo.statut() eq 'EN_COURS' ? '' : 'is-hidden'}"
                         data-rdv-id="<c:out value='${positionInfo.rendezVousId()}' />">
                    <div class="wr-footer-row">
                        <p class="wr-muted"><fmt:message key="waiting.f29.placeholder" /></p>
                        <a id="f29ChatLink"
                           class="wr-btn wr-btn-primary"
                           href="<c:url value='/teleconsultation/chat'><c:param name='consultationId' value='${positionInfo.rendezVousId()}' /></c:url>">
                            <fmt:message key="waiting.f29.open_chat" />
                        </a>
                    </div>
                </section>
            </c:when>

            <c:when test="${not empty authorizedAppointment}">
                <section class="wr-card">
                    <h2 class="wr-card-title"><fmt:message key="waiting.appointment.title" /></h2>
                    <p class="wr-meta">
                        <fmt:message key="waiting.appointment.id" /> :
                        <strong><c:out value="${authorizedAppointment.rendezVousId()}" /></strong><br>
                        <fmt:message key="waiting.appointment.doctor" /> :
                        <strong><c:out value="${authorizedAppointment.medecinNom()}" /></strong>
                        (<c:out value="${authorizedAppointment.specialite()}" />)
                    </p>
                    <form method="post" action="<c:url value='/teleconsultation/attente' />">
                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}' />">
                        <input type="hidden" name="action" value="join">
                        <input type="hidden" name="rdvId" value="<c:out value='${authorizedAppointment.rendezVousId()}' />">
                        <button type="submit" class="wr-btn wr-btn-primary">
                            <fmt:message key="waiting.appointment.join" />
                        </button>
                    </form>
                </section>
            </c:when>

            <c:otherwise>
                <div class="split">
                <section class="wr-card">
                    <h2 class="wr-card-title"><fmt:message key="waiting.select.title" /></h2>
                    <c:choose>
                        <c:when test="${not empty upcomingAppointments}">
                            <ul class="wr-list">
                                <c:forEach var="rdv" items="${upcomingAppointments}">
                                    <li class="wr-list-item">
                                        <div>
                                            <strong><c:out value="${rdv.medecinNom()}" /></strong>
                                            <span class="wr-muted">(<c:out value="${rdv.specialite()}" />)</span>
                                            <div class="wr-muted"><fmt:message key="waiting.select.rdv" /> : <c:out value="${rdv.rendezVousId()}" /></div>
                                        </div>
                                        <a class="wr-btn wr-btn-primary"
                                           href="<c:url value='/teleconsultation/attente'><c:param name='rdvId' value='${rdv.rendezVousId()}' /></c:url>">
                                            <fmt:message key="waiting.select.open" />
                                        </a>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:when>
                        <c:otherwise>
                            <div class="no-session">
                                <div id="session-icon"></div>
                                <h2><fmt:message key="waiting.select.empty" /></h2>
                                <a class="btn" href="<c:url value='/teleconsultation/attente'/>"><fmt:message key="waiting.action.refresh"/></a>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </section>
                <aside class="panel guide">
                    <h2>${currentLocale eq 'en' ? 'Your appointment' : 'Votre rendez-vous'}</h2>
                    <p>${currentLocale eq 'en' ? 'Choose an authorized appointment to see your place in line and your estimated wait.' : 'Sélectionnez un rendez-vous autorisé pour connaître votre position et votre temps d’attente estimé.'}</p>
                    <p>${currentLocale eq 'en' ? 'When the consultation starts, open the chat from this page.' : 'Dès le début de la consultation, ouvrez le chat depuis cette page.'}</p>
                    <a class="btn" href="<c:url value='/home'/>">${currentLocale eq 'en' ? 'Back to workspace' : 'Retour à mon espace'}</a>
                </aside>
                </div>
            </c:otherwise>
        </c:choose>
    </main>
</body>
</html>
