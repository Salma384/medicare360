package ma.upf.medicare.teleconsultation.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.ResourceBundle;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import org.junit.jupiter.api.Test;

class WaitingRoomI18nTest {

    @Test
    void frAndEnWaitingRoomBundlesMatchAndCoverAllStatuses() {
        ResourceBundle base = ResourceBundle.getBundle("i18n.waiting_room", Locale.ROOT);
        ResourceBundle fr = ResourceBundle.getBundle("i18n.waiting_room", Locale.FRENCH);
        ResourceBundle en = ResourceBundle.getBundle("i18n.waiting_room", Locale.ENGLISH);

        assertEquals(base.keySet(), fr.keySet());
        assertEquals(base.keySet(), en.keySet());

        for (String key : base.keySet()) {
            assertFalse(fr.getString(key).isBlank(), "Empty FR value for " + key);
            assertFalse(en.getString(key).isBlank(), "Empty EN value for " + key);
        }

        for (StatutTeleconsultation status : StatutTeleconsultation.values()) {
            String key = "waiting.status." + status.name();
            assertTrue(fr.containsKey(key), "Missing FR status key: " + key);
            assertTrue(en.containsKey(key), "Missing EN status key: " + key);
        }
    }
}
