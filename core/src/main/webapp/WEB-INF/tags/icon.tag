<%@ tag description="Inline SVG icon renderer for MediCare 360 (no CDN, CSP-safe)" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="name" required="true" rtexprvalue="true" %>

<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
    <c:choose>
        <c:when test="${name eq 'home'}">
            <path d="M3 10.5L12 3l9 7.5" />
            <path d="M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5" />
        </c:when>
        <c:when test="${name eq 'user'}">
            <circle cx="12" cy="8" r="4" />
            <path d="M4 20a8 8 0 0 1 16 0" />
        </c:when>
        <c:when test="${name eq 'users'}">
            <circle cx="9" cy="8" r="3.5" />
            <path d="M2 20a7 7 0 0 1 14 0" />
            <circle cx="17" cy="9" r="2.5" />
            <path d="M17.5 14a5.5 5.5 0 0 1 4.5 5.5" />
        </c:when>
        <c:when test="${name eq 'shield'}">
            <path d="M12 3l7 3v6c0 5-3.5 8-7 9-3.5-1-7-4-7-9V6l7-3z" />
            <path d="M9.5 12l2 2 3.5-4" />
        </c:when>
        <c:when test="${name eq 'activity'}">
            <polyline points="22 12 18 12 15 20 9 4 6 12 2 12" />
        </c:when>
        <c:when test="${name eq 'folder'}">
            <path d="M3 6a2 2 0 0 1 2-2h5l2 2h7a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6z" />
        </c:when>
        <c:when test="${name eq 'stethoscope'}">
            <path d="M6 3v5a4 4 0 0 0 8 0V3" />
            <path d="M10 12v3a5 5 0 0 0 10 0v-2" />
            <circle cx="20" cy="11" r="2" />
        </c:when>
        <c:when test="${name eq 'calendar'}">
            <rect x="3" y="4" width="18" height="17" rx="2" />
            <line x1="16" y1="2" x2="16" y2="6" />
            <line x1="8" y1="2" x2="8" y2="6" />
            <line x1="3" y1="10" x2="21" y2="10" />
        </c:when>
        <c:when test="${name eq 'heart'}">
            <path d="M12 21s-7-4.5-9-9a5.5 5.5 0 0 1 9-6 5.5 5.5 0 0 1 9 6c-2 4.5-9 9-9 9z" />
        </c:when>
        <c:when test="${name eq 'pill'}">
            <path d="M10.5 20.5L20.5 10.5a4.95 4.95 0 1 0-7-7L3.5 13.5a4.95 4.95 0 1 0 7 7z" />
            <line x1="8.5" y1="8.5" x2="15.5" y2="15.5" />
        </c:when>
        <c:when test="${name eq 'clipboard'}">
            <rect x="5" y="4" width="14" height="17" rx="2" />
            <path d="M9 4V2h6v2" />
            <line x1="9" y1="10" x2="15" y2="10" />
            <line x1="9" y1="14" x2="15" y2="14" />
        </c:when>
        <c:when test="${name eq 'flask'}">
            <path d="M9 3h6" />
            <path d="M10 3v5l-5 9a2 2 0 0 0 1.7 3h10.6a2 2 0 0 0 1.7-3l-5-9V3" />
        </c:when>
        <c:when test="${name eq 'file'}">
            <path d="M6 2h8l5 5v13a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z" />
            <polyline points="14 2 14 7 19 7" />
            <line x1="8" y1="13" x2="15" y2="13" />
            <line x1="8" y1="17" x2="13" y2="17" />
        </c:when>
        <c:when test="${name eq 'receipt'}">
            <path d="M5 3h14v18l-2.5-1.5L14 21l-2-1.5L10 21l-2.5-1.5L5 21V3z" />
            <line x1="8" y1="8" x2="16" y2="8" />
            <line x1="8" y1="12" x2="16" y2="12" />
            <line x1="8" y1="16" x2="12" y2="16" />
        </c:when>
        <c:when test="${name eq 'building'}">
            <rect x="4" y="3" width="16" height="18" rx="1" />
            <line x1="9" y1="8" x2="9" y2="8.01" />
            <line x1="15" y1="8" x2="15" y2="8.01" />
            <line x1="9" y1="12" x2="9" y2="12.01" />
            <line x1="15" y1="12" x2="15" y2="12.01" />
            <path d="M10 21v-4h4v4" />
        </c:when>
        <c:when test="${name eq 'bell'}">
            <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" />
            <path d="M13.73 21a2 2 0 0 1-3.46 0" />
        </c:when>
        <c:when test="${name eq 'chevron-left'}">
            <polyline points="15 18 9 12 15 6" />
        </c:when>
        <c:when test="${name eq 'arrow-right'}">
            <line x1="5" y1="12" x2="19" y2="12" />
            <polyline points="12 5 19 12 12 19" />
        </c:when>
        <c:otherwise>
            <circle cx="12" cy="12" r="8" />
        </c:otherwise>
    </c:choose>
</svg>
