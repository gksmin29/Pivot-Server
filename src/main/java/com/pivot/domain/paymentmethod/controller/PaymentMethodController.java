package com.pivot.domain.paymentmethod.controller;

import com.pivot.domain.auth.service.AuthService.AuthenticatedMember;
import com.pivot.domain.paymentmethod.dto.CreatePaymentMethodRequest;
import com.pivot.domain.paymentmethod.dto.PaymentMethodResponse;
import com.pivot.domain.paymentmethod.service.PaymentMethodCommandService;
import com.pivot.domain.paymentmethod.service.PaymentMethodQueryService;
import com.pivot.global.response.CustomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payment-methods")
@RequiredArgsConstructor
public class PaymentMethodController {
    private final PaymentMethodCommandService commandService;
    private final PaymentMethodQueryService queryService;

    @GetMapping
    @Operation(summary = "결제 수단 조회", description = "현재 회원이 등록한 결제 수단을 조회합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "결제 수단 조회 성공", useReturnTypeSchema = true)
    public CustomResponse<List<PaymentMethodResponse>> getPaymentMethods(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal) {
        return CustomResponse.success(queryService.getPaymentMethods(principal.memberId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "결제 수단 등록", description = "카드·계좌번호 없이 결제 수단 명칭을 등록합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "201", description = "결제 수단 등록 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "입력값 오류")
    @ApiResponse(responseCode = "409", description = "같은 이름의 결제 수단이 이미 있음")
    public CustomResponse<PaymentMethodResponse> createPaymentMethod(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @Valid @RequestBody CreatePaymentMethodRequest request) {
        return CustomResponse.created(commandService.createPaymentMethod(principal.memberId(), request));
    }
}
