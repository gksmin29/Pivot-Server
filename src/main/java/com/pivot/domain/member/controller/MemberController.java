package com.pivot.domain.member.controller;

import com.pivot.domain.member.dto.*;
import com.pivot.domain.member.service.MemberCommandService;
import com.pivot.domain.member.service.MemberQueryService;
import com.pivot.domain.auth.service.AuthService.AuthenticatedMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.pivot.global.response.CustomResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
public class MemberController {
    private final MemberCommandService service;
    private final MemberQueryService queryService;

    @GetMapping("/me")
    @Operation(summary = "본인 정보 조회", description = "Access Token으로 인증된 회원의 ID, 이메일, 닉네임을 조회합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "본인 정보 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "인증 누락·만료·로그아웃 또는 존재하지 않는 회원",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    public CustomResponse<MemberResponse> getMyInfo(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal) {
        return CustomResponse.success(queryService.getMyInfo(principal.memberId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "회원가입", description = "이메일, 비밀번호, 닉네임으로 회원을 생성합니다. 이메일은 중복될 수 없습니다.")
    @ApiResponse(responseCode = "201", description = "회원가입 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "입력값 형식 또는 제약 조건 오류",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    @ApiResponse(responseCode = "409", description = "이미 등록된 이메일",
            content = @io.swagger.v3.oas.annotations.media.Content(mediaType = "application/json",
                schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = CustomResponse.class)))
    public CustomResponse<MemberResponse> createMember(@Valid @RequestBody CreateMemberRequest request) {
        return CustomResponse.created(service.createMember(request));
    }
}
