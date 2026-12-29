package com.pivot.domain.member.service;

import com.pivot.domain.member.dto.MemberResponse;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.exception.CommonErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberQueryService {
    private final MemberRepository repository;

    public MemberResponse getMyInfo(Long memberId) {
        return repository.findById(memberId)
                .map(MemberResponse::from)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
    }
}
