package com.pivot.domain.member.controller;

import com.pivot.domain.member.dto.*;
import com.pivot.domain.member.service.MemberCommandService;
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
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomResponse<MemberResponse> createMember(@Valid @RequestBody CreateMemberRequest request) {
        return CustomResponse.created(service.createMember(request));
    }
}
