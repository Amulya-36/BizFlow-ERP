package com.tenantflow;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(title = "TenantFlow ERP API", version = "1.0"),
    security = @SecurityRequirement(name = "tenantflowBearer"))
@SecurityScheme(name = "tenantflowBearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SpringBootApplication
public class TenantFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(TenantFlowApplication.class, args);
    }
}
