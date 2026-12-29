package ma.upf.medicare.billing.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SoapMutuelleClient implements MutuelleClient {

    private final String endpointUrl;
    private final HttpClient httpClient;

    public SoapMutuelleClient(
            @Value("${billing.mutuelle.endpoint-url:http://localhost:8085/ws/mutuelle}") String endpointUrl) {
        this.endpointUrl = endpointUrl;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    }

    @Override
    public Remboursement calculerRemboursement(
            String referencePatient, String regime, BigDecimal montant, String referenceOperation) {
        String soapXml = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:mut="http://mutuelle.medicare.upf.ma/">
               <soapenv:Header/>
               <soapenv:Body>
                  <mut:calculerRemboursement>
                     <referencePatient>%s</referencePatient>
                     <regime>%s</regime>
                     <montantPrestation>%s</montantPrestation>
                     <referenceOperation>%s</referenceOperation>
                  </mut:calculerRemboursement>
               </soapenv:Body>
            </soapenv:Envelope>
            """.formatted(referencePatient, regime == null ? "STANDARD" : regime, montant.toPlainString(), referenceOperation);

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpointUrl))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "text/xml; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(soapXml))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Erreur SOAP HTTP " + response.statusCode());
            }
            BigDecimal partMutuelle = extractDecimal(response.body(), "partMutuelle");
            BigDecimal partPatient = extractDecimal(response.body(), "partPatient");
            return new Remboursement(partMutuelle, partPatient);
        } catch (Exception ex) {
            throw new IllegalStateException("Mutuelle SOAP indisponible", ex);
        }
    }

    private static BigDecimal extractDecimal(String xml, String tag) {
        Matcher m = Pattern.compile("<" + tag + ">([^<]+)</" + tag + ">").matcher(xml);
        if (!m.find()) {
            throw new IllegalStateException("Champ SOAP manquant : " + tag);
        }
        return new BigDecimal(m.group(1).trim());
    }
}
