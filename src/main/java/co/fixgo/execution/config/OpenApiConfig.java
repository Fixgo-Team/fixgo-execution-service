package co.fixgo.execution.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/**
 * Configuracion del contrato OpenAPI 3 expuesto en Swagger UI (RNF-24).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI executionServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("FixGo Execution Service API")
                .version("v1")
                .description(
                        "Ejecucion tecnica en sitio: confirmacion de propiedad, informe de servicio, evidencia fotografica y garantia (technical-execution)."));
    }
}
