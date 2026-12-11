package com.example.workflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI approvalWorkflowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Approval Workflow REST API")
                        .description("Spring Boot + MongoDB REST API for User Management and Multi-State Approval Workflows")
                        .version("1.0.0"));
    }
}
