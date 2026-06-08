package pl.ldz.redis.dto;

import java.time.LocalDateTime;

public record UserDto(
  Long id,
  String name,
  String email,
  LocalDateTime createdAt,
  LocalDateTime updatedAt
) {}
