package ma.upf.medicare.dashboard.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.jupiter.api.Test;

class DashboardI18nTest {

    @Test
    void frAndEnDashboardBundlesMatchWithNonEmptyValues() {
        ResourceBundle base = ResourceBundle.getBundle("i18n.dashboard", Locale.ROOT);
        ResourceBundle fr = ResourceBundle.getBundle("i18n.dashboard", Locale.FRENCH);
        ResourceBundle en = ResourceBundle.getBundle("i18n.dashboard", Locale.ENGLISH);

        assertEquals(base.keySet(), fr.keySet());
        assertEquals(base.keySet(), en.keySet());

        for (String key : base.keySet()) {
            assertFalse(fr.getString(key).isBlank(), "Empty FR value for " + key);
            assertFalse(en.getString(key).isBlank(), "Empty EN value for " + key);
        }
    }
}
