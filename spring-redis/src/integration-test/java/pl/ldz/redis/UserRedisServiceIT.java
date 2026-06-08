package pl.ldz.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisReactiveAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.session.SessionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import pl.ldz.redis.dto.UserCreateDto;
import pl.ldz.redis.dto.UserResponseDto;
import pl.ldz.redis.repository.UserRepository;
import pl.ldz.redis.service.UserRedisService;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestRedisConfig.class)
@EnableAutoConfiguration(exclude = {
  RedisAutoConfiguration.class,
  RedisReactiveAutoConfiguration.class,
  RedisRepositoriesAutoConfiguration.class,
  SessionAutoConfiguration.class
})
@DisplayName("UserRedisService Integration Tests")
class UserRedisServiceIT {

  @Autowired
  private UserRedisService userRedisService;

  @Autowired
  private UserRepository userRepository;

  @BeforeEach
  void cleanUp() {
    userRepository.deleteAll();
  }

  // ── Create ────────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should create a user and return response with generated id")
  void shouldCreateUser() {
    UserCreateDto dto = new UserCreateDto("Jan Kowalski", "jan@example.com");

    UserResponseDto result = userRedisService.create(dto);

    assertThat(result.id()).isNotNull();
    assertThat(result.name()).isEqualTo("Jan Kowalski");
    assertThat(result.email()).isEqualTo("jan@example.com");
    assertThat(result.createdAt()).isNotNull();
  }

  @Test
  @DisplayName("should throw when creating user with duplicate email")
  void shouldThrowOnDuplicateEmail() {
    UserCreateDto dto = new UserCreateDto("Jan Kowalski", "dup@example.com");
    userRedisService.create(dto);

    assertThatThrownBy(() -> userRedisService.create(dto))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("dup@example.com");
  }

  // ── Read ──────────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should find user by id (DB fallback when Redis is mocked empty)")
  void shouldFindUserById() {
    UserResponseDto created = userRedisService.create(
      new UserCreateDto("Anna Nowak", "anna@example.com"));

    Optional<UserResponseDto> result = userRedisService.findById(created.id());

    assertThat(result).isPresent();
    assertThat(result.get().email()).isEqualTo("anna@example.com");
  }

  @Test
  @DisplayName("should return empty optional for non-existent id")
  void shouldReturnEmptyForMissingId() {
    Optional<UserResponseDto> result = userRedisService.findById(999L);
    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("should return all users")
  void shouldFindAllUsers() {
    userRedisService.create(new UserCreateDto("User One", "one@example.com"));
    userRedisService.create(new UserCreateDto("User Two", "two@example.com"));

    List<UserResponseDto> all = userRedisService.findAll();

    assertThat(all).hasSize(2);
  }

  // ── Update ────────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should update an existing user")
  void shouldUpdateUser() {
    UserResponseDto created = userRedisService.create(
      new UserCreateDto("Old Name", "old@example.com"));

    Optional<UserResponseDto> updated = userRedisService.update(
      created.id(), new UserCreateDto("New Name", "new@example.com"));

    assertThat(updated).isPresent();
    assertThat(updated.get().name()).isEqualTo("New Name");
    assertThat(updated.get().email()).isEqualTo("new@example.com");
  }

  @Test
  @DisplayName("should return empty optional when updating non-existent user")
  void shouldReturnEmptyOnUpdateMissing() {
    Optional<UserResponseDto> result = userRedisService.update(
      999L, new UserCreateDto("X", "x@example.com"));
    assertThat(result).isEmpty();
  }

  // ── Delete ────────────────────────────────────────────────────────────────

  @Test
  @DisplayName("should delete an existing user")
  void shouldDeleteUser() {
    UserResponseDto created = userRedisService.create(
      new UserCreateDto("To Delete", "del@example.com"));

    boolean deleted = userRedisService.delete(created.id());

    assertThat(deleted).isTrue();
    assertThat(userRedisService.findById(created.id())).isEmpty();
  }

  @Test
  @DisplayName("should return false when deleting non-existent user")
  void shouldReturnFalseOnDeleteMissing() {
    boolean result = userRedisService.delete(999L);
    assertThat(result).isFalse();
  }
}
