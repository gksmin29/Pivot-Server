package com.pivot.domain.budget.controller;

import com.pivot.domain.auth.service.AuthService.AuthenticatedMember;
import com.pivot.domain.budget.dto.BudgetResponse;
import com.pivot.domain.budget.dto.CreateBudgetRequest;
import com.pivot.domain.budget.service.BudgetCommandService;
import com.pivot.domain.budget.service.BudgetQueryService;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.exception.CommonErrorCode;
import com.pivot.global.response.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/v1/budgets")
@RequiredArgsConstructor
@Validated
public class BudgetController {
    private final BudgetCommandService commandService;
    private final BudgetQueryService queryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "월 예산 등록", description = "KST 기준 현재 월의 예산을 등록합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "201", description = "월 예산 등록 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "현재 월이 아니거나 입력값이 올바르지 않음",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증 누락·만료·로그아웃",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "409", description = "해당 월 예산이 이미 등록됨",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    public CustomResponse<BudgetResponse> createBudget(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @Valid @RequestBody CreateBudgetRequest request) {
        return CustomResponse.created(commandService.createBudget(principal.memberId(), request));
    }

    @GetMapping("/{yearMonth}")
    @Operation(summary = "월 예산 조회", description = "회원 본인의 월 예산과 일일 기본 배분액을 조회합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "조회 성공. 미등록 월은 registered=false이며 예산 금액 필드는 null입니다.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "연월 경로 형식 오류",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증 누락·만료·로그아웃",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    public CustomResponse<BudgetResponse> getBudget(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @PathVariable @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String yearMonth) {
        try {
            return CustomResponse.success(queryService.getBudget(principal.memberId(), YearMonth.parse(yearMonth)));
        } catch (DateTimeParseException exception) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }
}
