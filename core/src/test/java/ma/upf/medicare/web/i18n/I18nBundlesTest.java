package ma.upf.medicare.web.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import ma.upf.medicare.web.model.MenuItem;
import ma.upf.medicare.web.model.NavigationMenuBuilder;
import org.junit.jupiter.api.Test;

class I18nBundlesTest {

    @Test
    void frAndEnBundlesContainSameKeysAndNonEmptyValues() {
        ResourceBundle base = ResourceBundle.getBundle("i18n.messages", Locale.ROOT);
        ResourceBundle fr = ResourceBundle.getBundle("i18n.messages", Locale.FRENCH);
        ResourceBundle en = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH);

        Set<String> baseKeys = base.keySet();
        assertEquals(baseKeys, fr.keySet(), "FR bundle keys must match base bundle");
        assertEquals(baseKeys, en.keySet(), "EN bundle keys must match base bundle");

        for (String key : baseKeys) {
            assertFalse(fr.getString(key).isBlank(), "Empty FR value for key: " + key);
            assertFalse(en.getString(key).isBlank(), "Empty EN value for key: " + key);
        }
    }

    @Test
    void allSevenRolesAndMenuItemsHaveValidTranslationsInFrAndEn() {
        ResourceBundle fr = ResourceBundle.getBundle("i18n.messages", Locale.FRENCH);
        ResourceBundle en = ResourceBundle.getBundle("i18n.messages", Locale.ENGLISH);

        for (String role : NavigationMenuBuilder.ALL_ROLES) {
            assertTrue(fr.containsKey("role." + role), "Missing FR role key: " + role);
            assertTrue(en.containsKey("role." + role), "Missing EN role key: " + role);

            List<MenuItem> items = NavigationMenuBuilder.buildMenu(List.of(role));
            for (MenuItem item : items) {
                assertTrue(fr.containsKey(item.labelKey()), "Missing FR label: " + item.labelKey());
                assertTrue(en.containsKey(item.labelKey()), "Missing EN label: " + item.labelKey());
                assertTrue(fr.containsKey(item.descriptionKey()), "Missing FR desc: " + item.descriptionKey());
                assertTrue(en.containsKey(item.descriptionKey()), "Missing EN desc: " + item.descriptionKey());
            }
        }
    }
}
