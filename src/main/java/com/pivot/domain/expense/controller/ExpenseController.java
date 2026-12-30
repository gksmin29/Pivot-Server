package com.pivot.domain.expense.controller;

import com.pivot.domain.auth.service.AuthService.AuthenticatedMember;
import com.pivot.domain.expense.dto.CreateExpenseRequest;
import com.pivot.domain.expense.dto.ExpensePageResponse;
import com.pivot.domain.expense.dto.ExpenseResponse;
import com.pivot.domain.expense.entity.Expense;
import com.pivot.domain.expense.service.ExpenseCommandService;
import com.pivot.domain.expense.service.ExpenseQueryService;
import com.pivot.global.response.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
@Validated
public class ExpenseController {
    private final ExpenseCommandService commandService;
    private final ExpenseQueryService queryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "소비 등록", description = "본인의 소비를 등록하고, 월 예산이 있으면 발생일 기준 가용액과 초과액을 반환합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "201", description = "소비 등록 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "입력값 오류, 미래 소비 일시 또는 사용할 수 없는 분류·결제 수단")
    public CustomResponse<ExpenseResponse> createExpense(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @Valid @RequestBody CreateExpenseRequest request) {
        return CustomResponse.created(commandService.createExpense(principal.memberId(), request));
    }

    @GetMapping
    @Operation(summary = "소비 목록 조회", description = "기간·카테고리·지출 유형으로 필터링하며 소비 시각과 ID 내림차순 커서 페이지네이션을 제공합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "소비 페이지 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "날짜 범위, 커서 또는 페이지 크기 오류")
    public CustomResponse<ExpensePageResponse> getExpenses(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @Parameter(description = "조회 시작일(KST), 포함")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @Parameter(description = "조회 종료일(KST), 포함")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @Parameter(description = "카테고리 ID") @RequestParam(required = false) Long categoryId,
            @Parameter(description = "지출 유형") @RequestParam(required = false) Expense.ExpenseType expenseType,
            @Parameter(description = "이전 응답의 nextCursor") @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지 크기(기본 20, 최대 100)")
            @RequestParam(required = false) @Min(1) @Max(100) Integer size) {
        return CustomResponse.success(queryService.getExpenses(principal.memberId(), fromDate, toDate,
                categoryId, expenseType, cursor, size));
    }

    @GetMapping("/{expenseId}")
    @Operation(summary = "소비 상세 조회", description = "본인 소유 소비 기록 하나를 조회합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "소비 상세 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "소비 기록이 없거나 본인 소유가 아님")
    public CustomResponse<ExpenseResponse> getExpense(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @PathVariable Long expenseId) {
        return CustomResponse.success(queryService.getExpense(principal.memberId(), expenseId));
    }
}
