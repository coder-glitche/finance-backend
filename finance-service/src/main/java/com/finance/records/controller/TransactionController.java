package com.finance.records.controller;

import com.finance.records.dto.ApiResponse;
import com.finance.records.dto.PagedResponse;
import com.finance.records.dto.TransactionRequest;
import com.finance.records.dto.TransactionResponse;
import com.finance.records.enums.TransactionType;
import com.finance.records.security.UserPrincipal;
import com.finance.records.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    /**
     * Create a transaction.
     * Roles: ANALYST, ADMIN
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TransactionResponse>> create(
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        TransactionResponse response = transactionService.create(request, caller);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Transaction created", response));
    }

    /**
     * List transactions with optional filters and pagination.
     * Roles: VIEWER, ANALYST, ADMIN
     *
     * Query params:
     *   type        — INCOME | EXPENSE
     *   category    — partial match (case-insensitive)
     *   startDate   — yyyy-MM-dd
     *   endDate     — yyyy-MM-dd
     *   page        — 0-based (default 0)
     *   size        — page size, max 100 (default 20)
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<TransactionResponse>>> list(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PagedResponse<TransactionResponse> result =
                transactionService.findAll(type, category, startDate, endDate, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * Get a single transaction by ID.
     * Roles: VIEWER, ANALYST, ADMIN
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(transactionService.findById(id)));
    }

    /**
     * Update a transaction.
     * Roles: ADMIN (any record), ANALYST (own records only)
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal UserPrincipal caller) {
        TransactionResponse response = transactionService.update(id, request, caller);
        return ResponseEntity.ok(ApiResponse.ok("Transaction updated", response));
    }

    /**
     * Soft-delete a transaction.
     * Roles: ADMIN only
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal caller) {
        transactionService.softDelete(id, caller);
        return ResponseEntity.ok(ApiResponse.ok("Transaction deleted", null));
    }
}
