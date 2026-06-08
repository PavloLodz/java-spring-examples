package pl.ldz.redis;

import java.util.Collections;
import java.util.concurrent.TimeUnit;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Replaces the real RedisTemplate with a Mockito mock for integration tests.
 * This avoids any real Redis / Redisson connection attempt during context startup.
 * Redis interactions are stubbed so the service logic flows normally.
 */
@TestConfiguration
@SuppressWarnings("unchecked")
public class TestRedisConfig {

  @Bean
  @Primary
  public RedisTemplate<String, Object> redisTemplate() {
    RedisTemplate<String, Object> mock = Mockito.mock(RedisTemplate.class);
    HashOperations<String, Object, Object> hashOps = Mockito.mock(HashOperations.class);

    // opsForHash() returns mock hash ops
    Mockito.when(mock.opsForHash()).thenReturn(hashOps);

    // entries() returns empty map by default → always a cache miss, falls back to DB
    Mockito.when(hashOps.entries(Mockito.anyString()))
      .thenReturn(Collections.emptyMap());

    // putAll / expire / delete are no-ops (void or Boolean)
    Mockito.doNothing().when(hashOps).putAll(Mockito.anyString(), Mockito.anyMap());
    Mockito.when(mock.expire(Mockito.anyString(), Mockito.anyLong(),
      Mockito.any(TimeUnit.class))).thenReturn(Boolean.TRUE);
    Mockito.when(mock.delete(Mockito.anyString())).thenReturn(Boolean.TRUE);

    return mock;
  }
}
