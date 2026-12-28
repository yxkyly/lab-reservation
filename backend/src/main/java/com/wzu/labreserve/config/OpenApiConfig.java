package com.wzu.labreserve.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / SpringDoc 配置，访问地址：http://localhost:8080/swagger-ui.html
 */
@Configuration
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "登录接口返回的 token，填入时不需要加 Bearer 前缀（Swagger 会自动加）"
)
public class OpenApiConfig {

    @Bean
    public OpenAPI labReservationOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("高校实验室设备预约与审批系统 API")
                        .description("工业互联网应用系统后端技术 期末课程设计 —— 后端接口文档")
                        .version("1.0.0")
                        .contact(new Contact().name("杨兴魁").email("24219111336@stu.wzu.edu.cn")))
                .components(new Components())
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
