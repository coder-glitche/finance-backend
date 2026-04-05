package com.finance.records.service;

import com.finance.records.dto.TransactionRequest;
import com.finance.records.dto.TransactionResponse;
import com.finance.records.entity.Transaction;
import com.finance.records.enums.TransactionType;
import com.finance.records.exception.ResourceNotFoundException;
import com.finance.records.repository.TransactionRepository;
import com.finance.records.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @InjectMocks TransactionService transactionService;

    private Transaction sample;
    private TransactionRequest request;

    @BeforeEach
    void setUp() {
        sample = Transaction.builder()
                .id(1L)
                .amount(new BigDecimal("500.00"))
                .type(TransactionType.INCOME)
                .category("Salary")
                .date(LocalDate.now())
                .createdByUserId(2L)
                .build();

        request = new TransactionRequest();
        request.setAmount(new BigDecimal("500.00"));
        request.setType(TransactionType.INCOME);
        request.setCategory("Salary");
        request.setDate(LocalDate.now());
    }

    // ------------------------------------------------------------------
    // Create
    // ------------------------------------------------------------------

    @Test
    void create_succeeds_for_analyst() {
        UserPrincipal analyst = new UserPrincipal(2L, "bob", "ANALYST");
        when(transactionRepository.save(any())).thenReturn(sample);

        TransactionResponse response = transactionService.create(request, analyst);

        assertThat(response.getAmount()).isEqualByComparingTo("500.00");
        assertThat(response.getCategory()).isEqualTo("Salary");
    }

    @Test
    void create_throws_for_viewer() {
        UserPrincipal viewer = new UserPrincipal(3L, "carol", "VIEWER");

        assertThatThrownBy(() -> transactionService.create(request, viewer))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(transactionRepository);
    }

    // ------------------------------------------------------------------
    // Soft-delete
    // ------------------------------------------------------------------

    @Test
    void softDelete_succeeds_for_admin() {
        UserPrincipal admin = new UserPrincipal(1L, "admin", "ADMIN");
        when(transactionRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sample));
        when(transactionRepository.save(any())).thenReturn(sample);

        transactionService.softDelete(1L, admin);

        assertThat(sample.isDeleted()).isTrue();
        verify(transactionRepository).save(sample);
    }

    @Test
    void softDelete_throws_for_analyst() {
        UserPrincipal analyst = new UserPrincipal(2L, "bob", "ANALYST");

        assertThatThrownBy(() -> transactionService.softDelete(1L, analyst))
                .isInstanceOf(AccessDeniedException.class);
        verify(transactionRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // Update ownership rule
    // ------------------------------------------------------------------

    @Test
    void update_throws_when_analyst_edits_others_record() {
        // sample was created by userId=2, analyst has userId=99
        UserPrincipal analyst = new UserPrincipal(99L, "eve", "ANALYST");
        when(transactionRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sample));

        assertThatThrownBy(() -> transactionService.update(1L, request, analyst))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void findById_throws_not_found_for_missing_id() {
        when(transactionRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
