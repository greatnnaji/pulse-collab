package com.pulse.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI metadata for the Swagger UI at /docs. Every endpoint requires a JWT bearer
 * token unless it opts out with @SecurityRequirements (auth and health endpoints).
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI pulseCollabOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Pulse Collab API")
                        .version("1.0")
                        .description("""
                                REST API behind Pulse Collab, a real-time team chat.

                                **Try it:** call `POST /api/auth/demo`, copy the `token` from the response,
                                click **Authorize**, and paste it in. Then you can list groups and read or
                                post messages as the demo user.

                                Live updates are not REST: clients connect to the STOMP WebSocket at `/ws`
                                and subscribe to `/topic/groups/{groupId}`, where every new message is broadcast."""))
                // Relative URL: "Try it out" calls the same origin the page was loaded from. A generated
                // URL would be http:// behind Render's TLS-terminating proxy and get blocked as mixed content.
                .servers(List.of(new Server().url("/").description("This server")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
