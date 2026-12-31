package com.bigfito.booking.adapter.in.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Declares HTTP Basic in the API documentation, which enables the Authorize button of Swagger UI.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Booking API", version = "v1"),
        security = @SecurityRequirement(name = OpenApiConfig.BASIC_SCHEME))
@SecurityScheme(name = OpenApiConfig.BASIC_SCHEME, type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {

    static final String BASIC_SCHEME = "basicAuth";
}
