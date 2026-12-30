package ma.upf.medicare.mutuelle;

import jakarta.xml.ws.Endpoint;
import jakarta.xml.ws.Service;
import javax.xml.namespace.QName;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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

    @Test
    void plafondAnnuel_partielPuisEpuise_troisPrestations() {
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(tempDir.resolve("plafond.properties"));

        // 1. Prestation PREMIUM 6000 DH -> 4800 DH remboursés, restant 200 DH
        var r1 = service.calculerRemboursement("PAT-PLAF", "PREMIUM", new BigDecimal("6000.00"), "OP-P1");
        assertTrue(r1.eligible());
        assertEquals(new BigDecimal("4800.00"), r1.partMutuelle());
        assertEquals(new BigDecimal("1200.00"), r1.partPatient());
        assertEquals(new BigDecimal("200.00"), r1.plafondRestant());

        // 2. Prestation PREMIUM 1000 DH -> limitée à 200 DH, part patient 800 DH, restant 0 DH
        var r2 = service.calculerRemboursement("PAT-PLAF", "PREMIUM", new BigDecimal("1000.00"), "OP-P2");
        assertTrue(r2.eligible());
        assertEquals(new BigDecimal("200.00"), r2.partMutuelle());
        assertEquals(new BigDecimal("800.00"), r2.partPatient());
        assertEquals(new BigDecimal("0.00"), r2.plafondRestant());

        // 3. Troisième prestation -> remboursement nul, totalité à la charge du patient
        var r3 = service.calculerRemboursement("PAT-PLAF", "PREMIUM", new BigDecimal("500.00"), "OP-P3");
        assertFalse(r3.eligible());
        assertEquals(new BigDecimal("0.00"), r3.partMutuelle());
        assertEquals(new BigDecimal("500.00"), r3.partPatient());
        assertEquals(new BigDecimal("0.00"), r3.plafondRestant());
    }

    @Test
    void idempotence_collisionReferenceNeProvoquePasDoubleConsommation() {
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(tempDir.resolve("idemp.properties"));
        var r1 = service.calculerRemboursement("PAT-A", "PREMIUM", new BigDecimal("1000.00"), "OP-SAME");
        var r2 = service.calculerRemboursement("PAT-B", "STANDARD", new BigDecimal("2000.00"), "OP-SAME");
        assertEquals(r1.referencePriseEnCharge(), r2.referencePriseEnCharge());
        assertEquals(new BigDecimal("800.00"), r2.partMutuelle());

        // Le plafond de PAT-B ne doit pas avoir été consommé
        var rB = service.calculerRemboursement("PAT-B", "STANDARD", new BigDecimal("100.00"), "OP-B1");
        assertEquals(new BigDecimal("4930.00"), rB.plafondRestant());
    }

    @Test
    void validationEntrees_etIsolationPatients_etRegimeDefaut() {
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(tempDir.resolve("val.properties"));

        assertThrows(IllegalArgumentException.class,
            () -> service.calculerRemboursement(null, "PREMIUM", new BigDecimal("100.00"), "OP-1"));
        assertThrows(IllegalArgumentException.class,
            () -> service.calculerRemboursement("  ", "PREMIUM", new BigDecimal("100.00"), "OP-2"));
        assertThrows(IllegalArgumentException.class,
            () -> service.calculerRemboursement("PAT-1", "PREMIUM", null, "OP-3"));
        assertThrows(IllegalArgumentException.class,
            () -> service.calculerRemboursement("PAT-1", "PREMIUM", BigDecimal.ZERO, "OP-4"));

        // Régime inconnu -> taux par défaut 0.50
        var rDef = service.calculerRemboursement("PAT-ISO-1", "INCONNU", new BigDecimal("200.00"), "OP-DEF");
        assertEquals(new BigDecimal("0.50"), rDef.tauxApplique());
        assertEquals(new BigDecimal("100.00"), rDef.partMutuelle());

        // Isolation entre patients
        var rIso2 = service.calculerRemboursement("PAT-ISO-2", "STANDARD", new BigDecimal("1000.00"), "OP-ISO2");
        assertEquals(new BigDecimal("4300.00"), rIso2.plafondRestant());
    }

    @Test
    void concurrence_plafondJamaisDepasseEtEtatNonCorrompu() throws Exception {
        Path state = tempDir.resolve("concurrent.properties");
        MutuelleSoapServiceImpl service = new MutuelleSoapServiceImpl(state);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Callable<MutuelleSoapService.RemboursementResultat>> tasks = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            final int idx = i;
            tasks.add(() -> service.calculerRemboursement(
                "PAT-CONC", "PREMIUM", new BigDecimal("1000.00"), "OP-C-" + idx));
        }
        List<Future<MutuelleSoapService.RemboursementResultat>> futures = pool.invokeAll(tasks);
        pool.shutdown();

        BigDecimal totalMutuelle = BigDecimal.ZERO;
        for (Future<MutuelleSoapService.RemboursementResultat> f : futures) {
            totalMutuelle = totalMutuelle.add(f.get().partMutuelle());
        }
        assertEquals(0, new BigDecimal("5000.00").compareTo(totalMutuelle));

        // Rechargement après concurrence : état intact et plafond épuisé
        MutuelleSoapServiceImpl reloaded = new MutuelleSoapServiceImpl(state);
        var after = reloaded.calculerRemboursement("PAT-CONC", "PREMIUM", new BigDecimal("100.00"), "OP-AFTER");
        assertEquals(new BigDecimal("0.00"), after.partMutuelle());
    }

    @Test
    void clientJaxWsReel_deserialiseReponseSoapViaWsdl() throws Exception {
        String url = "http://127.0.0.1:18086/ws/mutuelle";
        Endpoint endpoint = Endpoint.publish(url, new MutuelleSoapServiceImpl(tempDir.resolve("jaxws.properties")));
        try {
            URL wsdlUrl = URI.create(url + "?wsdl").toURL();
            QName serviceName = new QName("http://mutuelle.medicare.upf.ma/", "MutuelleSoapServiceImplService");
            Service soapService = Service.create(wsdlUrl, serviceName);
            MutuelleSoapService port = soapService.getPort(MutuelleSoapService.class);

            var res = port.calculerRemboursement("PAT-JAXWS", "STANDARD", new BigDecimal("1000.00"), "OP-JAXWS-1");
            assertTrue(res.eligible());
            assertEquals(new BigDecimal("700.00"), res.partMutuelle());
            assertEquals(new BigDecimal("300.00"), res.partPatient());
            assertEquals(new BigDecimal("4300.00"), res.plafondRestant());
        } finally {
            endpoint.stop();
        }
    }
}
