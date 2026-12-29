package ma.upf.medicare.mutuelle;

import jakarta.xml.ws.Endpoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MutuelleSoapTest {

    @TempDir
    Path tempDir;

    @Test
    void calculerRemboursement_respectePlafondEtIdempotence() {
        Path state = tempDir.resolve("state.properties");
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(state);
        var r1 = service.calculerRemboursement("PAT-1", "PREMIUM", new BigDecimal("1000.00"), "OP-1");
        assertEquals(new BigDecimal("800.00"), r1.partMutuelle());
        assertEquals(new BigDecimal("200.00"), r1.partPatient());

        var r1Replay = service.calculerRemboursement("PAT-1", "PREMIUM", new BigDecimal("1000.00"), "OP-1");
        assertEquals(r1.referencePriseEnCharge(), r1Replay.referencePriseEnCharge());

        // Redémarrage simulé : rechargement depuis le fichier
        MutuelleSoapServiceImpl restarted = new MutuelleSoapServiceImpl(state);
        var r2 = restarted.calculerRemboursement("PAT-1", "PREMIUM", new BigDecimal("6000.00"), "OP-2");
        assertEquals(new BigDecimal("4200.00"), r2.partMutuelle());
        assertEquals(new BigDecimal("1800.00"), r2.partPatient());
        assertEquals(new BigDecimal("0.00"), r2.plafondRestant());
    }

    @Test
    void montantInvalide_leveException() {
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(tempDir.resolve("invalid.properties"));
        assertThrows(IllegalArgumentException.class,
            () -> service.calculerRemboursement("PAT-1", "STANDARD", new BigDecimal("-10.00"), "OP-ERR"));
    }

    @Test
    void endpointSoapReseau_exposeWsdlEtRepondAuxRequetesXml() throws Exception {
        String url = "http://127.0.0.1:18085/ws/mutuelle";
        Endpoint endpoint = Endpoint.publish(url, new MutuelleSoapServiceImpl(tempDir.resolve("net.properties")));
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> wsdlResp = client.send(
                HttpRequest.newBuilder(URI.create(url + "?wsdl")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            assertEquals(200, wsdlResp.statusCode());
            assertTrue(wsdlResp.body().contains("calculerRemboursement"));

            String soapXml = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:mut="http://mutuelle.medicare.upf.ma/">
                   <soapenv:Header/>
                   <soapenv:Body>
                      <mut:calculerRemboursement>
                         <referencePatient>PAT-NET</referencePatient>
                         <regime>PREMIUM</regime>
                         <montantPrestation>500.00</montantPrestation>
                         <referenceOperation>OP-NET-1</referenceOperation>
                      </mut:calculerRemboursement>
                   </soapenv:Body>
                </soapenv:Envelope>
                """;
            HttpResponse<String> soapResp = client.send(
                HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "text/xml; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(soapXml))
                    .build(),
                HttpResponse.BodyHandlers.ofString());
            assertEquals(200, soapResp.statusCode());
            assertTrue(soapResp.body().contains("400.00"));
            assertTrue(soapResp.body().contains("100.00"));
        } finally {
            endpoint.stop();
        }
    }
}
