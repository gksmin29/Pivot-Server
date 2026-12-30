package com.pivot.domain.expense.service;

import com.pivot.domain.expense.dto.ExpensePageResponse;
import com.pivot.domain.expense.dto.ExpenseResponse;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.exception.ExpenseErrorCode;
import com.pivot.domain.expense.repository.ExpenseRepository;
import com.pivot.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExpenseQueryService {
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final ExpenseRepository repository;

    public ExpensePageResponse getExpenses(Long memberId, LocalDate fromDate, LocalDate toDate,
                                           Long categoryId, Expense.ExpenseType expenseType,
                                           String cursor, Integer requestedSize) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BusinessException(ExpenseErrorCode.INVALID_DATE_RANGE);
        }
        int size = requestedSize == null ? DEFAULT_PAGE_SIZE : requestedSize;
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(com.pivot.global.exception.CommonErrorCode.INVALID_INPUT);
        }
        CursorPosition position = cursor == null || cursor.isBlank() ? null : decodeCursor(cursor);
        Instant from = fromDate == null ? null : fromDate.atStartOfDay(KOREA).toInstant();
        Instant to = toDate == null ? null : toDate.plusDays(1).atStartOfDay(KOREA).toInstant();

        List<Expense> records = repository.findPage(memberId, from, to, categoryId, expenseType,
                position == null ? null : position.occurredAt(), position == null ? null : position.id(),
                PageRequest.ofSize(size + 1));
        boolean hasNext = records.size() > size;
        List<Expense> page = hasNext ? records.subList(0, size) : records;
        String nextCursor = hasNext ? encodeCursor(page.get(page.size() - 1)) : null;
        return new ExpensePageResponse(page.stream().map(ExpenseResponse::from).toList(), nextCursor, hasNext);
    }

    public ExpenseResponse getExpense(Long memberId, Long expenseId) {
        return repository.findByIdAndMemberId(expenseId, memberId)
                .map(ExpenseResponse::from)
                .orElseThrow(() -> new BusinessException(ExpenseErrorCode.EXPENSE_NOT_FOUND));
    }

    private String encodeCursor(Expense expense) {
        String value = expense.getOccurredAt() + "|" + expense.getId();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private CursorPosition decodeCursor(String value) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", -1);
            if (parts.length != 2) throw new IllegalArgumentException();
            Instant occurredAt = Instant.parse(parts[0]);
            long id = Long.parseLong(parts[1]);
            if (id < 1) throw new IllegalArgumentException();
            return new CursorPosition(occurredAt, id);
        } catch (IllegalArgumentException | DateTimeException exception) {
            throw new BusinessException(ExpenseErrorCode.INVALID_CURSOR);
        }
    }

    private record CursorPosition(Instant occurredAt, Long id) {}
}
