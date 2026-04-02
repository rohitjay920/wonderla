package com.wonderla.adapter.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfiguration {

    @Bean
    public OpenAPI usersMicroserviceOpenAPI() {

        // Define server environments
        Server localhost = new Server();
        localhost.setUrl("http://localhost:9090/");
        localhost.setDescription("Localhost environment");

        Server dev = new Server();
        dev.setUrl("http://localhost:9090/");
        dev.setDescription("Development environment");

        Server pro = new Server();
        pro.setUrl("http://wonderla-adapter-prod.ap-south-1.elasticbeanstalk.com:9090/");
        pro.setDescription("Production environment");

        Server test = new Server();
        test.setUrl("http://wonderla-adapter.ap-south-1.elasticbeanstalk.com:9090/");
        test.setDescription("Test environment");


        // Define license information
        License mitLicense = new License().name("MIT License").url("https://choosealicense.com/licenses/mit/");

        // Define API info
        Info info = new Info()
                .title("Adapter Application RESTful Web Service documentation")
                .version("1.0")
                .description("This API exposes endpoints to manage AcrossGeo Application.")
                .license(mitLicense);

        // Define security scheme for API Key
        final String apiKeySchemeName = "apiKeyAuth";
        SecurityScheme apiKeyScheme = new SecurityScheme()
                .name("X-API-KEY") // Header name expected
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER) // You can use HEADER, QUERY, or COOKIE
                .description("API Key Authentication");

        // Add security requirement to the API
        SecurityRequirement securityRequirement = new SecurityRequirement().addList(apiKeySchemeName);

        // Build OpenAPI definition
        return new OpenAPI()
                .info(info)
                .servers(List.of(localhost, dev, pro, test))
                .addSecurityItem(securityRequirement)
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes(apiKeySchemeName, apiKeyScheme));
    }

}
