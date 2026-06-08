package pl.ldz.redis.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.ldz.redis.dto.UserCreateDto;
import pl.ldz.redis.dto.UserResponseDto;
import pl.ldz.redis.service.UserRedisService;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "CRUD operations backed by RedisTemplate (Hash) + PostgreSQL fallback")
public class UserController {

  private static final Logger log = LoggerFactory.getLogger(UserController.class);

  private final UserRedisService userRedisService;

  public UserController(UserRedisService userRedisService) {
  this.userRedisService = userRedisService;
  }

  // ── POST /api/users ───────────────────────────────────────────────────────

  @Operation(
  summary = "Create a new user",
  description = "Persists the user in PostgreSQL and caches it in Redis under key `user:{id}`.")
  @ApiResponses({
  @ApiResponse(responseCode = "201", description = "User created",
    content = @Content(schema = @Schema(implementation = UserResponseDto.class))),
  @ApiResponse(responseCode = "400", description = "Validation error or duplicate email",
    content = @Content(schema = @Schema()))
  })
  @PostMapping
  public ResponseEntity<UserResponseDto> create(
    @Valid @RequestBody UserCreateDto dto) {
  log.info("POST /api/users email={}", dto.email());
  UserResponseDto created = userRedisService.create(dto);
  return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  // ── GET /api/users ────────────────────────────────────────────────────────

  @Operation(
  summary = "List all users",
  description = "Returns all users from PostgreSQL (no Redis cache for list operations).")
  @ApiResponses({
  @ApiResponse(responseCode = "200", description = "User list returned",
    content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserResponseDto.class))))
  })
  @GetMapping
  public ResponseEntity<List<UserResponseDto>> findAll() {
  log.info("GET /api/users");
  return ResponseEntity.ok(userRedisService.findAll());
  }

  // ── GET /api/users/{id} ───────────────────────────────────────────────────

  @Operation(
  summary = "Get user by ID",
  description = "Checks Redis first (Hash at `user:{id}`); falls back to PostgreSQL on cache miss.")
  @ApiResponses({
  @ApiResponse(responseCode = "200", description = "User found",
    content = @Content(schema = @Schema(implementation = UserResponseDto.class))),
  @ApiResponse(responseCode = "404", description = "User not found",
    content = @Content(schema = @Schema()))
  })
  @GetMapping("/{id}")
  public ResponseEntity<UserResponseDto> findById(
    @Parameter(description = "User ID", required = true, example = "1")
    @PathVariable Long id) {
  log.info("GET /api/users/{}", id);
  return userRedisService.findById(id)
    .map(ResponseEntity::ok)
    .orElse(ResponseEntity.notFound().build());
  }

  // ── PUT /api/users/{id} ───────────────────────────────────────────────────

  @Operation(
  summary = "Update an existing user",
  description = "Updates the user in PostgreSQL and refreshes the Redis Hash for `user:{id}`.")
  @ApiResponses({
  @ApiResponse(responseCode = "200", description = "User updated",
    content = @Content(schema = @Schema(implementation = UserResponseDto.class))),
  @ApiResponse(responseCode = "400", description = "Validation error",
    content = @Content(schema = @Schema())),
  @ApiResponse(responseCode = "404", description = "User not found",
    content = @Content(schema = @Schema()))
  })
  @PutMapping("/{id}")
  public ResponseEntity<UserResponseDto> update(
    @Parameter(description = "User ID", required = true, example = "1")
    @PathVariable Long id,
    @Valid @RequestBody UserCreateDto dto) {
  log.info("PUT /api/users/{} email={}", id, dto.email());
  return userRedisService.update(id, dto)
    .map(ResponseEntity::ok)
    .orElse(ResponseEntity.notFound().build());
  }

  // ── DELETE /api/users/{id} ────────────────────────────────────────────────

  @Operation(
  summary = "Delete a user",
  description = "Removes the user from PostgreSQL and evicts `user:{id}` from Redis.")
  @ApiResponses({
  @ApiResponse(responseCode = "204", description = "User deleted"),
  @ApiResponse(responseCode = "404", description = "User not found",
    content = @Content(schema = @Schema()))
  })
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
    @Parameter(description = "User ID", required = true, example = "1")
    @PathVariable Long id) {
  log.info("DELETE /api/users/{}", id);
  return userRedisService.delete(id)
    ? ResponseEntity.noContent().build()
    : ResponseEntity.notFound().build();
  }
}
