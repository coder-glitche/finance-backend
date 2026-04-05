package com.finance.records.service;

import com.finance.records.dto.PagedResponse;
import com.finance.records.dto.TransactionRequest;
import com.finance.records.dto.TransactionResponse;
import com.finance.records.entity.Transaction;
import com.finance.records.enums.TransactionType;
import com.finance.records.exception.ResourceNotFoundException;
import com.finance.records.repository.TransactionRepository;
import com.finance.records.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;

    // ------------------------------------------------------------------
    // Create — ANALYST or ADMIN
    // ------------------------------------------------------------------

    @Transactional
    public TransactionResponse create(TransactionRequest request, UserPrincipal caller) {
        if (caller.isViewer()) {
            throw new AccessDeniedException("Viewers cannot create transactions");
        }
        Transaction tx = Transaction.builder()
                .amount(request.getAmount())
                .type(request.getType())
                .category(request.getCategory().trim())
                .date(request.getDate())
                .notes(request.getNotes())
                .createdByUserId(caller.getUserId())
                .build();

        return toResponse(transactionRepository.save(tx));
    }

    // ------------------------------------------------------------------
    // Read (with filters + pagination) — all roles
    // ------------------------------------------------------------------

    public PagedResponse<TransactionResponse> findAll(
            TransactionType type,
            String category,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size) {

        if (size > 100) size = 100; // cap page size
        Pageable pageable = PageRequest.of(page, size);
        Page<Transaction> result = transactionRepository.findWithFilters(
                type, category, startDate, endDate, pageable);

        return PagedResponse.<TransactionResponse>builder()
                .content(result.getContent().stream().map(this::toResponse).toList())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    public TransactionResponse findById(Long id) {
        return toResponse(findOrThrow(id));
    }

    // ------------------------------------------------------------------
    // Update — ANALYST or ADMIN
    // ------------------------------------------------------------------

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request, UserPrincipal caller) {
        if (caller.isViewer()) {
            throw new AccessDeniedException("Viewers cannot update transactions");
        }
        Transaction tx = findOrThrow(id);

        // Analysts can only edit their own records
        if (!caller.isAdmin() && !tx.getCreatedByUserId().equals(caller.getUserId())) {
            throw new AccessDeniedException("Analysts can only modify their own transactions");
        }

        tx.setAmount(request.getAmount());
        tx.setType(request.getType());
        tx.setCategory(request.getCategory().trim());
        tx.setDate(request.getDate());
        tx.setNotes(request.getNotes());

        return toResponse(transactionRepository.save(tx));
    }

    // ------------------------------------------------------------------
    // Soft-delete — ADMIN only
    // ------------------------------------------------------------------

    @Transactional
    public void softDelete(Long id, UserPrincipal caller) {
        if (!caller.isAdmin()) {
            throw new AccessDeniedException("Only ADMINs can delete transactions");
        }
        Transaction tx = findOrThrow(id);
        tx.setDeleted(true);
        transactionRepository.save(tx);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Transaction findOrThrow(Long id) {
        return transactionRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + id));
    }

    public TransactionResponse toResponse(Transaction tx) {
        return TransactionResponse.builder()
                .id(tx.getId())
                .amount(tx.getAmount())
                .type(tx.getType())
                .category(tx.getCategory())
                .date(tx.getDate())
                .notes(tx.getNotes())
                .createdByUserId(tx.getCreatedByUserId())
                .createdAt(tx.getCreatedAt())
                .updatedAt(tx.getUpdatedAt())
                .build();
    }
}
