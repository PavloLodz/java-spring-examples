package pl.ldz.redis.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
public class OpenApiConfig {

  @Bean
  public OpenAPI customOpenAPI() {
    return new OpenAPI()
      .info(new Info()
        .title("Spring Redis Learning API")
        .description(
          "Educational API demonstrating Redis features: RedisTemplate CRUD, " +
          "caching, sessions, and hybrid PostgreSQL persistence.")
        .version("1.0.0")
        .contact(new Contact()
          .name("spring-redis")
          .url("https://github.com/ldz/spring-redis"))
        .license(new License()
          .name("MIT")
          .url("https://opensource.org/licenses/MIT")))
      .servers(List.of(
        new Server().url("http://localhost:8080").description("Local development")));
  }
}
