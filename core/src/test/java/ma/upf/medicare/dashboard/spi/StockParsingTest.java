package ma.upf.medicare.dashboard.spi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StockParsingTest {

    @Test
    void ignoreUnArticleIncomplet() {
        String complet = "{\"medicationCode\":\"A\",\"medicationName\":\"B\",\"currentStock\":0,\"threshold\":5}";
        String[] incomplets = {
            "{\"medicationName\":\"B\",\"currentStock\":0,\"threshold\":5}",
            "{\"medicationCode\":\"A\",\"currentStock\":0,\"threshold\":5}",
            "{\"medicationCode\":\"A\",\"medicationName\":\"B\",\"threshold\":5}",
            "{\"medicationCode\":\"A\",\"medicationName\":\"B\",\"currentStock\":0}"
        };
        String json = "[" + complet + "," + String.join(",", incomplets) + "]";

        assertEquals(1, RestPharmacyStockClient.parseStockOuts(json).totalOutOfStock());
    }

    @Test
    void retireLesBarresObliquesFinales() {
        assertEquals("http://service", Urls.sansSlashFinal("http://service//"));
        assertEquals("", Urls.sansSlashFinal("/"));
    }
}
