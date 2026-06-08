package pl.ldz.redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import pl.ldz.redis.dto.UserCreateDto;
import pl.ldz.redis.dto.UserResponseDto;
import pl.ldz.redis.service.UserRedisService;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

  private final UserRedisService userRedisService;

  public DataInitializer(UserRedisService userRedisService) {
  this.userRedisService = userRedisService;
  }

  @Override
  public void run(String... args) {
  log.info("Initializing sample data...");

  createIfAbsent("Alice Kowalski", "alice@example.com");
  createIfAbsent("Bob Nowak",     "bob@example.com");
  createIfAbsent("Carol Wiśniewska", "carol@example.com");

  log.info("Sample data initialization complete");
  }

  private void createIfAbsent(String name, String email) {
  try {
    UserResponseDto user = userRedisService.create(new UserCreateDto(name, email));
    log.info("Sample user created: id={}, email={}", user.id(), user.email());
  } catch (IllegalArgumentException e) {
    log.info("Sample user already exists: email={}", email);
  }
  }
}
