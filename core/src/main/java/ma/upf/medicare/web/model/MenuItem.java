package ma.upf.medicare.web.model;

/**
 * Immutable navigation item rendered in the application sidebar and dashboard.
 */
public record MenuItem(
        String id,
        String labelKey,
        String descriptionKey,
        String path,
        String iconName,
        boolean available
) {
}
