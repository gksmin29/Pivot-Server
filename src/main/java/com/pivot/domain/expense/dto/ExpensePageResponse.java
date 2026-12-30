package com.pivot.domain.expense.dto;

import java.util.List;

public record ExpensePageResponse(List<ExpenseResponse> items, String nextCursor, boolean hasNext) {}
