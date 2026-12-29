package com.pivot.domain.auth.service;

import com.pivot.domain.auth.entity.LoginSession;
import com.pivot.domain.auth.repository.*;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.global.jwt.JwtProvider;
import com.pivot.global.exception.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.time.*;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class AuthServiceTests {
    @Test @DisplayName("재발급은 토큰을 교체하지만 활동 시각을 연장하지 않고 로그아웃은 현재 로그인만 해제한다")
    void refreshAndLogout() {
        Instant now=Instant.parse("2026-01-01T00:00:00Z");
        Clock clock=Clock.fixed(now,ZoneOffset.UTC);
        byte[] key=new byte[32];new java.security.SecureRandom().nextBytes(key);
        var jwt=new JwtProvider(Base64.getEncoder().encodeToString(key),clock);
        var members=mock(MemberRepository.class);
        var sessions=mock(LoginSessionRepository.class);
        var attempts=mock(LoginAttemptRepository.class);
        var manager=mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenAnswer(i -> new SimpleTransactionStatus());
        var service=new AuthService(members,sessions,attempts,new BCryptPasswordEncoder(),jwt,clock,manager);
        var session=LoginSession.create(1L,false,now.minusSeconds(600));
        String old=jwt.issue(1L,session.getId(),"refresh",now.plusSeconds(3600));
        session.rotate(AuthService.hash(old));
        when(sessions.findLocked(session.getId())).thenReturn(Optional.of(session));
        when(members.existsById(1L)).thenReturn(true);
        var issued=service.refresh(old);
        assertThat(issued.refreshToken()).isNotEqualTo(old);
        assertThat(session.getLastActivityAt()).isEqualTo(now.minusSeconds(600));
        assertThatThrownBy(() -> service.refresh(old)).isInstanceOf(BusinessException.class);
        service.logout(issued.refreshToken());
        assertThat(session.isActive()).isFalse();
        assertThatThrownBy(() -> service.authenticate(issued.response().accessToken())).isInstanceOf(BusinessException.class);
        service.logout(issued.refreshToken());
    }
}
