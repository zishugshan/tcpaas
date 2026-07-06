package com.imscpaas.number.config;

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

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("IMS Cloud CPaaS Number Management Service API")
                .version("1.0.0")
                .description("REST API for phone number management including search, purchase, configuration, and porting")
                .contact(new Contact()
                    .name("IMS CPaaS Team")
                    .email("support@imscpaas.com")
                    .url("https://imscpaas.com"))
                .license(new License()
                    .name("Proprietary")
                    .url("https://imscpaas.com/license")))
            .servers(List.of(
                new Server().url("https://api.imscpaas.com").description("Production"),
                new Server().url("https://staging-api.imscpaas.com").description("Staging"),
                new Server().url("http://localhost:8080").description("Local Development")
            ))
            .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
            .components(new io.swagger.v3.oas.models.Components()
                .addSecuritySchemes("BearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }
}
