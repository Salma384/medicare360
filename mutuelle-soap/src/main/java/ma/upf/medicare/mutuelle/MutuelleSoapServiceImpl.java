package ma.upf.medicare.mutuelle;

import jakarta.jws.WebService;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@WebService(endpointInterface = "ma.upf.medicare.mutuelle.MutuelleSoapService")
public class MutuelleSoapServiceImpl implements MutuelleSoapService {

    private static final BigDecimal PLAFOND_ANNUEL = new BigDecimal("5000.00");
    private final Map<String, BigDecimal> consommeParPatient = new ConcurrentHashMap<>();
    private final Map<String, RemboursementResultat> operationsIdempotentes = new ConcurrentHashMap<>();
    private final Path storagePath;

    public MutuelleSoapServiceImpl() {
        this(Path.of(System.getProperty("mutuelle.storage.path", "data/mutuelle-state.properties")));
    }

    public MutuelleSoapServiceImpl(Path storagePath) {
        this.storagePath = storagePath;
        chargerEtat();
    }

    @Override
    public synchronized RemboursementResultat calculerRemboursement(
            String referencePatient, String regime, BigDecimal montantPrestation, String referenceOperation) {
        if (referencePatient == null || referencePatient.isBlank()) {
            throw new IllegalArgumentException("Référence patient obligatoire");
        }
        if (montantPrestation == null || montantPrestation.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant de prestation doit être strictement positif");
        }
        if (referenceOperation != null && operationsIdempotentes.containsKey(referenceOperation)) {
            return operationsIdempotentes.get(referenceOperation);
        }
        BigDecimal taux = switch (regime == null ? "" : regime.toUpperCase()) {
            case "PREMIUM" -> new BigDecimal("0.80");
            case "STANDARD" -> new BigDecimal("0.70");
            default -> new BigDecimal("0.50");
        };
        BigDecimal dejaConsomme = consommeParPatient.getOrDefault(referencePatient, BigDecimal.ZERO);
        BigDecimal restant = PLAFOND_ANNUEL.subtract(dejaConsomme).max(BigDecimal.ZERO);
        BigDecimal theorique = montantPrestation.multiply(taux).setScale(2, RoundingMode.HALF_UP);
        BigDecimal partMutuelle = theorique.min(restant);
        BigDecimal partPatient = montantPrestation.subtract(partMutuelle).setScale(2, RoundingMode.HALF_UP);

        consommeParPatient.put(referencePatient, dejaConsomme.add(partMutuelle));
        RemboursementResultat res = new RemboursementResultat(
            partMutuelle.compareTo(BigDecimal.ZERO) > 0,
            taux,
            PLAFOND_ANNUEL,
            restant.subtract(partMutuelle),
            partMutuelle,
            partPatient,
            "PEC-" + UUID.randomUUID()
        );
        if (referenceOperation != null && !referenceOperation.isBlank()) {
            operationsIdempotentes.put(referenceOperation, res);
        }
        sauvegarderEtat();
        return res;
    }

    private void chargerEtat() {
        if (storagePath == null || !Files.exists(storagePath)) {
            return;
        }
        Properties props = new Properties();
        try (var in = Files.newInputStream(storagePath)) {
            props.load(in);
            for (String key : props.stringPropertyNames()) {
                if (key.startsWith("patient.")) {
                    consommeParPatient.put(key.substring("patient.".length()), new BigDecimal(props.getProperty(key)));
                } else if (key.startsWith("op.")) {
                    String[] parts = props.getProperty(key).split("\\|");
                    if (parts.length == 7) {
                        operationsIdempotentes.put(key.substring("op.".length()), new RemboursementResultat(
                            Boolean.parseBoolean(parts[0]),
                            new BigDecimal(parts[1]),
                            new BigDecimal(parts[2]),
                            new BigDecimal(parts[3]),
                            new BigDecimal(parts[4]),
                            new BigDecimal(parts[5]),
                            parts[6]
                        ));
                    }
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void sauvegarderEtat() {
        if (storagePath == null) {
            return;
        }
        Properties props = new Properties();
        consommeParPatient.forEach((k, v) -> props.setProperty("patient." + k, v.toPlainString()));
        operationsIdempotentes.forEach((k, v) -> props.setProperty("op." + k, String.join("|",
            String.valueOf(v.eligible()),
            v.tauxApplique().toPlainString(),
            v.plafondAnnuel().toPlainString(),
            v.plafondRestant().toPlainString(),
            v.partMutuelle().toPlainString(),
            v.partPatient().toPlainString(),
            v.referencePriseEnCharge()
        )));
        try {
            if (storagePath.getParent() != null) {
                Files.createDirectories(storagePath.getParent());
            }
            try (var out = Files.newOutputStream(storagePath)) {
                props.store(out, "Mutuelle SOAP Simulator State");
            }
        } catch (IOException ignored) {
        }
    }
}
