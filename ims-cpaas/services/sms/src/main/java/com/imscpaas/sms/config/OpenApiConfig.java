package com.imscpaas.sms.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name:sms-service}")
    private String appName;

    @Bean
    public OpenAPI smsServiceOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("IMS Cloud CPaaS SMS Service API")
                        .description("RESTful API for sending, receiving, and managing SMS/MMS messages, " +
                                "templates, campaigns, and delivery reports")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("IMS Cloud Platform Team")
                                .email("support@imscpaas.com")
                                .url("https://imscpaas.com"))
                        .license(new License()
                                .name("Commercial License")
                                .url("https://imscpaas.com/license")))
                .servers(List.of(
                        new Server().url("https://api.imscpaas.com").description("Production"),
                        new Server().url("https://staging-api.imscpaas.com").description("Staging"),
                        new Server().url("http://localhost:8080").description("Local Development")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Provide your API bearer token")));
    }
}
