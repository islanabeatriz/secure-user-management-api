package com.islanacarvalho.userhub.controller;

import com.islanacarvalho.userhub.business.UserService;
import com.islanacarvalho.userhub.infrastructure.dto.request.CreateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.request.UpdateUserDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.config.OpenApiConfig;
import com.islanacarvalho.userhub.infrastructure.security.AuthenticatedUser;
import com.islanacarvalho.userhub.infrastructure.security.Authorization;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Users")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Register a new user (public)")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Invalid request body")
    @ApiResponse(responseCode = "409", description = "Email already registered")
    @PostMapping
    public ResponseEntity<UserResponseDTO> createUser(@RequestBody @Valid CreateUserDTO request) {
        UserResponseDTO user = userService.createUser(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(user.id())
                .toUri();
        return ResponseEntity.created(location).body(user);
    }

    @Operation(summary = "List users, optionally filtered by email (admin only)",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "Page of users")
    @ApiResponse(responseCode = "403", description = "Caller is not an admin")
    @PreAuthorize(Authorization.ADMIN)
    @GetMapping
    public Page<UserResponseDTO> listUsers(
            @Parameter(description = "Exact email (case-insensitive)") @RequestParam(required = false) String email,
            @PageableDefault(sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return userService.listUsers(email, pageable);
    }

    @Operation(summary = "Get the authenticated user",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @GetMapping("/me")
    public UserResponseDTO me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return userService.getUser(principal.id());
    }

    @Operation(summary = "Get a user by id (owner or admin)",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "User found")
    @ApiResponse(responseCode = "403", description = "Not the owner nor an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @PreAuthorize(Authorization.SELF_OR_ADMIN)
    @GetMapping("/{id}")
    public UserResponseDTO getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }

    @Operation(summary = "Partially update a user (owner or admin)",
            description = "Only the fields sent are changed. The password is stored hashed with BCrypt.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Invalid request body")
    @ApiResponse(responseCode = "403", description = "Not the owner nor an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "Email already registered or concurrent modification")
    @PreAuthorize(Authorization.SELF_OR_ADMIN)
    @PatchMapping("/{id}")
    public UserResponseDTO updateUser(@PathVariable Long id, @RequestBody @Valid UpdateUserDTO request) {
        return userService.updateUser(id, request);
    }

    @Operation(summary = "Delete a user (owner or admin)",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "204", description = "User deleted")
    @ApiResponse(responseCode = "403", description = "Not the owner nor an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @PreAuthorize(Authorization.SELF_OR_ADMIN)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
