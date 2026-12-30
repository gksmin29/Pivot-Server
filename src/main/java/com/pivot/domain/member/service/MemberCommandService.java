package com.pivot.domain.member.service;

import com.pivot.domain.member.dto.*;
import com.pivot.domain.member.entity.Member;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.domain.member.exception.MemberErrorCode;
import com.pivot.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.hibernate.exception.ConstraintViolationException;
import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class MemberCommandService {
    private final MemberRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public MemberResponse createMember(CreateMemberRequest request) {
        if (repository.existsByEmail(request.email())) {
            log.warn("[MemberCommandService]: 회원가입 거절 reason=email_already_exists");
            throw new BusinessException(MemberErrorCode.MEMBER_EMAIL_ALREADY_EXISTS);
        }
        Member member = Member.create(request.email(), passwordEncoder.encode(request.password()),
                request.nickname(), Instant.now(clock));
        try {
            Member savedMember = repository.saveAndFlush(member);
            log.info("[MemberCommandService]: 회원가입 성공 memberId={}", savedMember.getId());
            return MemberResponse.from(savedMember);
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    if (name != null && (name.equals("uk_member_email") || name.endsWith(".uk_member_email"))) {
                        log.warn("[MemberCommandService]: 회원가입 거절 reason=email_already_exists");
                        throw new BusinessException(MemberErrorCode.MEMBER_EMAIL_ALREADY_EXISTS);
                    }
                }
            }
            throw exception;
        }
    }
}
