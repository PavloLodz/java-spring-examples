package pl.ldz.redis;

import java.util.Collections;
import java.util.concurrent.TimeUnit;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
Inimport org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Test configuration that replaces all Redis infrastructure with no-op mocks.
 *
 * WHY RedisConnectionFactory is needed:
 *   @EnableRedisHttpSession on SpringRedisApplication directly imports
 *   RedisHttpSessionConfiguration, which @Autowired-injects RedisConnectionFactory.
 *   This is a direct import — not auto-configuration — so it cannot be excluded.
 *   Providing a mock here satisfies the dependency without connecting to any server.
 *
 * WHY RedisTemplate is needed:
 *   UserRedisService depends on RedisTemplate<String, Object>.
 *   The mock stubs hash operations so the service logic flows through to the JPA layer.
 */
@TestConfiguration
@SuppressWarnings("unchecked")
public class TestRedisConfig {

  // ── RedisConnectionFactory ────────────────────────────────────────────────
  // Required by RedisHttpSessionConfiguration (imported by @EnableRedisHttpSession).
  // The mock returns a no-op RedisConnection so no network calls are made.

  @Bean
  @Primary
  public RedisConnectionFactory redisConnectionFactory() {
    RedisConnectionFactory factory = Mockito.mock(RedisConnectionFactory.class);
    RedisConnection connection = Mockito.mock(RedisConnection.class);
    Mockito.when(factory.getConnection()).thenReturn(connection);
    return factory;
  }

  // ── RedisTemplate ─────────────────────────────────────────────────────────
  // Required by UserRedisService. Always returns an empty hash so all reads
  // fall through to the JPA/H2 database — the actual layer being tested.

  @Bean
  @Primary
  public RedisTemplate<String, Object> redisTemplate() {
    RedisTemplate<String, Object> mock = Mockito.mock(RedisTemplate.class);
    HashOperations<String, Object, Object> hashOps = Mockito.mock(HashOperations.class);

    Mockito.when(mock.opsForHash()).thenReturn(hashOps);

    // Always cache miss → falls back to DB
    Mockito.when(hashOps.entries(Mockito.anyString()))
      .thenReturn(Collections.emptyMap());

    // Writes are no-ops
    Mockito.doNothing().when(hashOps).putAll(Mockito.anyString(), Mockito.anyMap());
    Mockito.when(mock.expire(Mockito.anyString(), Mockito.anyLong(),
      Mockito.any(TimeUnit.class))).thenReturn(Boolean.TRUE);
    Mockito.when(mock.delete(Mockito.anyString())).thenReturn(Boolean.TRUE);

    return mock;
  }
}
