package ma.upf.medicare.billing.integration;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.Service;
import jakarta.xml.ws.soap.SOAPBinding;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.xml.namespace.QName;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.Map;

@Component
public class SoapMutuelleClient implements MutuelleClient {

    private static final String NAMESPACE = "http://mutuelle.medicare.upf.ma/";
    private static final QName SERVICE_NAME = new QName(NAMESPACE, "MutuelleSoapServiceImplService");
    private static final QName PORT_NAME = new QName(NAMESPACE, "MutuelleSoapServiceImplPort");

    private final String endpointUrl;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;
    private final CircuitBreaker circuitBreaker;

    public SoapMutuelleClient(
            @Value("${billing.mutuelle.endpoint-url:http://localhost:8085/ws/mutuelle}") String endpointUrl,
            @Value("${billing.mutuelle.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${billing.mutuelle.read-timeout-ms:5000}") int readTimeoutMs,
            @Value("${billing.mutuelle.cb.failure-rate-threshold:50}") float failureRateThreshold,
            @Value("${billing.mutuelle.cb.sliding-window-size:4}") int slidingWindowSize,
            @Value("${billing.mutuelle.cb.wait-duration-open-ms:2000}") long waitDurationOpenMs,
            @Value("${billing.mutuelle.cb.permitted-half-open-calls:2}") int permittedHalfOpenCalls) {
        this.endpointUrl = endpointUrl;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .failureRateThreshold(failureRateThreshold)
            .slidingWindowSize(slidingWindowSize)
            .minimumNumberOfCalls(slidingWindowSize)
            .waitDurationInOpenState(Duration.ofMillis(waitDurationOpenMs))
            .permittedNumberOfCallsInHalfOpenState(permittedHalfOpenCalls)
            .build();
        this.circuitBreaker = CircuitBreaker.of("mutuelleSoap", config);
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    @Override
    public Remboursement calculerRemboursement(
            String referencePatient, String regime, BigDecimal montant, String referenceOperation) {
        try {
            return circuitBreaker.executeSupplier(() -> invokeSoap(
                referencePatient, regime, montant, referenceOperation));
        } catch (CallNotPermittedException ex) {
            throw new IllegalStateException("CircuitBreaker mutuelleSoap OUVERT", ex);
        }
    }

    private Remboursement invokeSoap(
            String referencePatient, String regime, BigDecimal montant, String referenceOperation) {
        try {
            Service service = Service.create(URI.create(endpointUrl + "?wsdl").toURL(), SERVICE_NAME);
            MutuellePortType port = service.getPort(PORT_NAME, MutuellePortType.class);

            Map<String, Object> ctx = ((BindingProvider) port).getRequestContext();
            ctx.put("jakarta.xml.ws.client.connectionTimeout", connectTimeoutMs);
            ctx.put("jakarta.xml.ws.client.receiveTimeout", readTimeoutMs);

            RemboursementResultat res = port.calculerRemboursement(
                referencePatient,
                regime == null ? "STANDARD" : regime,
                montant,
                referenceOperation
            );
            if (res == null || res.partMutuelle == null || res.partPatient == null) {
                throw new IllegalStateException("Réponse SOAP Mutuelle incomplète");
            }
            return new Remboursement(res.partMutuelle, res.partPatient);
        } catch (Exception ex) {
            throw new IllegalStateException("Mutuelle SOAP indisponible", ex);
        }
    }

    @WebService(name = "MutuelleSoapService", targetNamespace = NAMESPACE)
    public interface MutuellePortType {
        @WebMethod
        RemboursementResultat calculerRemboursement(
            @WebParam(name = "referencePatient") String referencePatient,
            @WebParam(name = "regime") String regime,
            @WebParam(name = "montantPrestation") BigDecimal montantPrestation,
            @WebParam(name = "referenceOperation") String referenceOperation
        );
    }

    public static class RemboursementResultat {
        public boolean eligible;
        public BigDecimal tauxApplique;
        public BigDecimal plafondAnnuel;
        public BigDecimal plafondRestant;
        public BigDecimal partMutuelle;
        public BigDecimal partPatient;
        public String referencePriseEnCharge;
    }
}
