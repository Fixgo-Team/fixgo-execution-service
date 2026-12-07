package co.fixgo.execution.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.webmvc.core.configuration.MultipleOpenApiSupportConfiguration;
import org.springdoc.webmvc.core.configuration.SpringDocWebMvcConfiguration;
import org.springdoc.webmvc.ui.SwaggerConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import co.fixgo.execution.controller.AuditLogController;
import co.fixgo.execution.controller.OwnershipConfirmationController;
import co.fixgo.execution.controller.ServiceReportController;
import co.fixgo.execution.security.ApiSecurityErrorHandler;
import co.fixgo.execution.service.AuditLogService;
import co.fixgo.execution.service.OwnershipConfirmationService;
import co.fixgo.execution.service.ServiceReportService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(controllers = {
        AuditLogController.class,
        OwnershipConfirmationController.class,
        ServiceReportController.class
})
@Import({OpenApiConfig.class, SecurityConfig.class, ApiSecurityErrorHandler.class})
@ImportAutoConfiguration({
        SpringDocConfiguration.class,
        SpringDocConfigProperties.class,
        SpringDocWebMvcConfiguration.class,
        MultipleOpenApiSupportConfiguration.class,
        SwaggerConfig.class,
        SwaggerUiConfigProperties.class,
        SwaggerUiOAuthProperties.class
})
class OpenApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private OwnershipConfirmationService ownershipConfirmationService;

    @MockitoBean
    private ServiceReportService serviceReportService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void contractExposesInfoPathsAndSchemas() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value(Matchers.startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("FixGo Execution Service API"))
                .andExpect(jsonPath("$.info.version").value("v1"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/audit-logs']").exists())
                .andExpect(jsonPath("$.paths['/api/ownership-confirmations']").exists())
                .andExpect(jsonPath("$.paths['/api/service-reports']").exists())
                .andExpect(jsonPath("$.paths['/api/service-reports/request/{requestId}/warranty-status']").exists())
                .andExpect(jsonPath("$.components.schemas.OwnershipConfirmationRequestDto").exists())
                .andExpect(jsonPath("$.components.schemas.OwnershipConfirmationResponseDto").exists())
                .andExpect(jsonPath("$.components.schemas.ServiceReportRequestDto").exists())
                .andExpect(jsonPath("$.components.schemas.ServiceReportResponseDto").exists())
                .andExpect(jsonPath("$.components.schemas.WarrantyStatusResponseDto").exists())
                .andExpect(jsonPath("$.components.schemas.AuditLogResponseDto").exists());
    }

    @Test
    void contractHasNoBrokenRefs() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = JsonMapper.builder().build().readTree(json);
        List<String> broken = new ArrayList<>();
        collectBrokenRefs(root, root, broken);
        assertThat(broken).isEmpty();
    }

    @Test
    void swaggerUiIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    private static void collectBrokenRefs(JsonNode root, JsonNode node, List<String> broken) {
        if (node.isObject()) {
            JsonNode ref = node.get("$ref");
            if (ref != null && ref.isString()) {
                String pointer = ref.asString();
                if (!pointer.startsWith("#/") || root.at(pointer.substring(1)).isMissingNode()) {
                    broken.add(pointer);
                }
            }
            node.forEach(child -> collectBrokenRefs(root, child, broken));
        } else if (node.isArray()) {
            node.forEach(child -> collectBrokenRefs(root, child, broken));
        }
    }
}
