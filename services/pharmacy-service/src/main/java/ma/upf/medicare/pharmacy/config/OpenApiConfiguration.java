package ma.upf.medicare.pharmacy.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI pharmacyOpenApi() {
        return new OpenAPI().info(new Info()
            .title("MediCare360 — Pharmacy API")
            .version("v1")
            .description("Gestion du catalogue des médicaments et des lots (fonctionnalité F-15, responsable E3)."));
    }
}
