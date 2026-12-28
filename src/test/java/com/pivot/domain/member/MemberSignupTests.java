package com.pivot.domain.member;

import com.pivot.domain.member.dto.CreateMemberRequest;
import com.pivot.domain.member.entity.Member;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.domain.member.service.MemberCommandService;
import com.pivot.global.exception.BusinessException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberSignupTests {
    @Test
    @DisplayName("정규화와 입력 경계를 검증하고 비밀번호는 문자열 출력에서 제외한다")
    void validation() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var request = new CreateMemberRequest(" USER@example.com ", "Example123!", " 사용자_1 ");
            assertThat(request.email()).isEqualTo("user@example.com");
            assertThat(request.nickname()).isEqualTo("사용자_1");
            assertThat(validator.validate(request)).isEmpty();
            assertThat(request.toString()).doesNotContain(request.password());
            for (String nickname : new String[]{"a", "a".repeat(21), "닉네임!", " ", "a b"}) {
                assertThat(validator.validate(new CreateMemberRequest("user@example.com", "Example123!", nickname))).isNotEmpty();
            }
            for (String password : new String[]{"Abc123!", "A1!" + "a".repeat(13), "abcdefgh", "Abc12345", "Abc123! "}) {
                assertThat(validator.validate(new CreateMemberRequest("user@example.com", password, "사용자"))).isNotEmpty();
            }
            for (String nickname : new String[]{"ab", "a".repeat(20)}) {
                assertThat(validator.validate(new CreateMemberRequest("user@example.com", "Abcd123!", nickname))).isEmpty();
            }
            assertThat(validator.validate(new CreateMemberRequest(null, null, null))).hasSize(3);
            assertThat(validator.validate(new CreateMemberRequest("invalid", "Example123!", "사용자"))).isNotEmpty();
        }
    }

    @Test
    @DisplayName("가입 시 비밀번호를 해시하고 기본 역할과 UTC 시각을 저장한다")
    void signup() {
        var repository = mock(MemberRepository.class);
        var encoder = new BCryptPasswordEncoder(10);
        var now = Instant.parse("2026-01-01T00:00:00Z");
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> {
            Member member = invocation.getArgument(0);
            assertThat(encoder.matches("Example123!", member.getPasswordHash())).isTrue();
            assertThat(member.getRole()).isEqualTo(Member.Role.ROLE_USER);
            assertThat(member.getCreatedAt()).isEqualTo(now);
            return member;
        });
        var service = new MemberCommandService(repository, encoder, Clock.fixed(now, ZoneOffset.UTC));
        var response = service.createMember(new CreateMemberRequest("user@example.com", "Example123!", "사용자"));
        assertThat(response.email()).isEqualTo("user@example.com");
        assertThat(response.toString()).doesNotContain("Example123!");
    }

    @Test
    @DisplayName("중복 이메일은 저장 전에 거절한다")
    void duplicate() {
        var repository = mock(MemberRepository.class);
        when(repository.existsByEmail("user@example.com")).thenReturn(true);
        var encoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        var service = new MemberCommandService(repository, encoder, Clock.systemUTC());
        assertThatThrownBy(() -> service.createMember(new CreateMemberRequest("user@example.com", "Example123!", "사용자")))
                .isInstanceOf(BusinessException.class);
        verify(repository, never()).saveAndFlush(any());
        verifyNoInteractions(encoder);
    }
}
