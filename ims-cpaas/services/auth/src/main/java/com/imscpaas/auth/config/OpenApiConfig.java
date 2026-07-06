package com.imscpaas.auth.config;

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

    @Value("${springdoc.info.title:IMS CPaaS Auth Service API}")
    private String title;

    @Value("${springdoc.info.version:1.0.0}")
    private String version;

    @Value("${springdoc.info.description:Authentication and Authorization API for IMS Cloud CPaaS Platform}")
    private String description;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title(title)
                .version(version)
                .description(description)
                .contact(new Contact()
                    .name("IMS CPaaS Team")
                    .email("dev@imscpaas.com")
                    .url("https://imscpaas.com"))
                .license(new License()
                    .name("Proprietary")
                    .url("https://imscpaas.com/license")))
            .servers(List.of(
                new Server().url("http://localhost:8081").description("Local Development"),
                new Server().url("https://auth.imscpaas.com").description("Production")))
            .components(new Components()
                .addSecuritySchemes("Bearer Authentication", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Provide a JWT token with 'Bearer ' prefix"))
                .addSecuritySchemes("ApiKey Authentication", new SecurityScheme()
                    .type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.HEADER)
                    .name("X-Api-Key")
                    .description("Provide an API key")))
            .addSecurityItem(new SecurityRequirement()
                .addList("Bearer Authentication")
                .addList("ApiKey Authentication"));
    }
}
