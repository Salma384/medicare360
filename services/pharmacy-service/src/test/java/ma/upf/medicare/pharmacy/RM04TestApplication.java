package ma.upf.medicare.pharmacy;

import java.util.List;
import java.util.Optional;
import ma.upf.medicare.pharmacy.integration.OrdonnanceProvider;
import ma.upf.medicare.pharmacy.repository.MedicamentRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class RM04TestApplication {

    public static void main(String[] args) {
        SpringApplication.from(PharmacyServiceApplication::main)
            .with(RM04TestApplication.class)
            .run(args);
    }

    @Bean
    @Primary
    OrdonnanceProvider rm04OrdonnanceProvider(MedicamentRepository repository) {
        return reference -> {
            if (!"ORD-RM04-E2E".equals(reference)) {
                return Optional.empty();
            }

            return repository.findByCode("AMOX-RM04")
                .map(medicament -> new OrdonnanceProvider.Ordonnance(
                    reference,
                    "PATIENT-RM04",
                    "VALIDEE",
                    List.of(new OrdonnanceProvider.LignePrescrite(
                        medicament.getId(), 8))
                ));
        };
    }
}
