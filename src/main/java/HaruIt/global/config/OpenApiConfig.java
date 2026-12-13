package HaruIt.global.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI haruItOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("HaruIt API")
                        .description("청소년 수면·생활습관·학습·건강 관리 플랫폼 하루잇 API")
                        .version("v1"));
    }
}
