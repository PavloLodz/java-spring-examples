package pl.ldz.redis.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.ldz.redis.dto.UserCreateDto;
import pl.ldz.redis.dto.UserDto;
import pl.ldz.redis.dto.UserResponseDto;
import pl.ldz.redis.entity.UserEntity;
import pl.ldz.redis.repository.UserRepository;

@Service
public class UserRedisService {

  private static final Logger log = LoggerFactory.getLogger(UserRedisService.class);
  private static final String KEY_PREFIX = "user:";
  private static final long TTL_MINUTES = 30;

  private final RedisTemplate<String, Object> redisTemplate;
  private final UserRepository userRepository;

  public UserRedisService(
      RedisTemplate<String, Object> redisTemplate,
      UserRepository userRepository) {
    this.redisTemplate = redisTemplate;
    this.userRepository = userRepository;
  }

  // ── Create ────────────────────────────────────────────────────────────────

  @Transactional
  public UserResponseDto create(UserCreateDto dto) {
    if (userRepository.existsByEmail(dto.email())) {
      throw new IllegalArgumentException("Email already exists: " + dto.email());
    }

    UserEntity entity = new UserEntity(dto.name(), dto.email());
    entity.setCreatedAt(LocalDateTime.now());
    entity.setUpdatedAt(LocalDateTime.now());
    UserEntity saved = userRepository.save(entity);

    storeInRedis(saved);
    log.info("User created: id={}, email={}", saved.getId(), saved.getEmail());
    return toResponseDto(saved);
  }

  // ── Read (single) ─────────────────────────────────────────────────────────

  public Optional<UserResponseDto> findById(Long id) {
    String key = KEY_PREFIX + id;

    // Try Redis first (hash)
    Map<Object, Object> hash = redisTemplate.opsForHash().entries(key);
    if (!hash.isEmpty()) {
      log.info("Cache hit for user id={}", id);
      return Optional.of(fromHash(hash));
    }

    // Fallback to PostgreSQL
    log.info("Cache miss for user id={}, loading from DB", id);
    return userRepository.findById(id).map(entity -> {
      storeInRedis(entity);
      return toResponseDto(entity);
    });
  }

  // ── Read (all) ────────────────────────────────────────────────────────────

  public List<UserResponseDto> findAll() {
    return userRepository.findAll().stream()
      .map(this::toResponseDto)
      .toList();
  }

  // ── Update ────────────────────────────────────────────────────────────────

  @Transactional
  public Optional<UserResponseDto> update(Long id, UserCreateDto dto) {
    return userRepository.findById(id).map(entity -> {
      entity.setName(dto.name());
      entity.setEmail(dto.email());
      entity.setUpdatedAt(LocalDateTime.now());
      UserEntity saved = userRepository.save(entity);

      storeInRedis(saved);
      log.info("User updated: id={}, email={}", saved.getId(), saved.getEmail());
      return toResponseDto(saved);
    });
  }

  // ── Delete ────────────────────────────────────────────────────────────────

  @Transactional
  public boolean delete(Long id) {
    if (!userRepository.existsById(id)) {
      return false;
    }
    userRepository.deleteById(id);
    redisTemplate.delete(KEY_PREFIX + id);
    log.info("User deleted: id={}", id);
    return true;
  }

  // ── Redis helpers ─────────────────────────────────────────────────────────

  private void storeInRedis(UserEntity entity) {
    String key = KEY_PREFIX + entity.getId();
    Map<String, String> hash = Map.of(
      "id",        String.valueOf(entity.getId()),
      "name",      entity.getName(),
      "email",     entity.getEmail(),
      "createdAt", entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : "",
      "updatedAt", entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : ""
    );
    redisTemplate.opsForHash().putAll(key, hash);
    redisTemplate.expire(key, TTL_MINUTES, TimeUnit.MINUTES);
    log.info("Stored user in Redis: key={}", key);
  }

  private UserResponseDto fromHash(Map<Object, Object> hash) {
    return new UserResponseDto(
      Long.parseLong((String) hash.get("id")),
      (String) hash.get("name"),
      (String) hash.get("email"),
      parseDateTime((String) hash.get("createdAt")),
      parseDateTime((String) hash.get("updatedAt"))
    );
  }

  private LocalDateTime parseDateTime(String value) {
    if (value == null || value.isBlank()) return null;
    return LocalDateTime.parse(value);
  }

  // ── DTO mapping ───────────────────────────────────────────────────────────

  private UserResponseDto toResponseDto(UserEntity entity) {
    return new UserResponseDto(
      entity.getId(),
      entity.getName(),
      entity.getEmail(),
      entity.getCreatedAt(),
      entity.getUpdatedAt()
    );
  }

  public UserDto toDto(UserEntity entity) {
    return new UserDto(
      entity.getId(),
      entity.getName(),
      entity.getEmail(),
      entity.getCreatedAt(),
      entity.getUpdatedAt()
    );
  }
}
