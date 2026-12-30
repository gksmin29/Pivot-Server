package com.pivot.domain.category.controller;

import com.pivot.domain.auth.service.AuthService.AuthenticatedMember;
import com.pivot.domain.category.dto.CategoryResponse;
import com.pivot.domain.category.dto.CreateCategoryRequest;
import com.pivot.domain.category.service.CategoryCommandService;
import com.pivot.domain.category.service.CategoryQueryService;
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
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryCommandService commandService;
    private final CategoryQueryService queryService;

    @GetMapping
    @Operation(summary = "카테고리 조회", description = "기본 분류와 현재 회원이 등록한 카테고리를 조회합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "카테고리 조회 성공", useReturnTypeSchema = true)
    public CustomResponse<List<CategoryResponse>> getCategories(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal) {
        return CustomResponse.success(queryService.getCategories(principal.memberId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "카테고리 등록", description = "회원의 상위 또는 하위 카테고리를 등록합니다.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "201", description = "카테고리 등록 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "입력값 또는 상위 카테고리 오류")
    @ApiResponse(responseCode = "409", description = "같은 이름의 카테고리가 이미 있음")
    public CustomResponse<CategoryResponse> createCategory(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedMember principal,
            @Valid @RequestBody CreateCategoryRequest request) {
        return CustomResponse.created(commandService.createCategory(principal.memberId(), request));
    }
}
