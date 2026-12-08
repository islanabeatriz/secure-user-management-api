package com.islanacarvalho.userhub.controller;

import com.islanacarvalho.userhub.business.BalanceService;
import com.islanacarvalho.userhub.infrastructure.dto.request.BalanceOperationDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.TransactionResponseDTO;
import com.islanacarvalho.userhub.infrastructure.dto.response.UserResponseDTO;
import com.islanacarvalho.userhub.infrastructure.config.OpenApiConfig;
import com.islanacarvalho.userhub.infrastructure.security.Authorization;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Balance")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@RestController
@RequestMapping("/users/{id}")
@RequiredArgsConstructor
public class BalanceController {

    private final BalanceService balanceService;

    @Operation(summary = "Add funds to a user's balance (admin only)")
    @ApiResponse(responseCode = "200", description = "Balance updated")
    @ApiResponse(responseCode = "400", description = "Invalid amount")
    @ApiResponse(responseCode = "403", description = "Caller is not an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @PreAuthorize(Authorization.ADMIN)
    @PostMapping("/balance/credit")
    public UserResponseDTO credit(@PathVariable Long id, @RequestBody @Valid BalanceOperationDTO request) {
        return balanceService.credit(id, request.amount());
    }

    @Operation(summary = "Withdraw funds from a user's balance (owner or admin)")
    @ApiResponse(responseCode = "200", description = "Balance updated")
    @ApiResponse(responseCode = "400", description = "Invalid amount")
    @ApiResponse(responseCode = "403", description = "Not the owner nor an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "422", description = "Insufficient balance")
    @PreAuthorize(Authorization.SELF_OR_ADMIN)
    @PostMapping("/balance/debit")
    public UserResponseDTO debit(@PathVariable Long id, @RequestBody @Valid BalanceOperationDTO request) {
        return balanceService.debit(id, request.amount());
    }

    @Operation(summary = "List the user's balance transactions, newest first (owner or admin)")
    @ApiResponse(responseCode = "200", description = "Page of transactions")
    @ApiResponse(responseCode = "403", description = "Not the owner nor an admin")
    @ApiResponse(responseCode = "404", description = "User not found")
    @PreAuthorize(Authorization.SELF_OR_ADMIN)
    @GetMapping("/transactions")
    public Page<TransactionResponseDTO> transactions(
            @PathVariable Long id,
            @PageableDefault(sort = {"createdAt", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return balanceService.listTransactions(id, pageable);
    }
}
