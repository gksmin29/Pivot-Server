package com.pivot.domain.member;

import com.pivot.domain.member.entity.Member;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.domain.member.service.MemberQueryService;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.exception.CommonErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.time.Instant;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberQueryServiceTests {
    @Test @DisplayName("조회 결과는 회원의 공개 정보만 반환한다")
    void getMyInfo() {
        var repository=mock(MemberRepository.class);
        var member=Member.create("user@example.com","hash-fixture","사용자",Instant.EPOCH);
        when(repository.findById(7L)).thenReturn(Optional.of(member));
        var response=new MemberQueryService(repository).getMyInfo(7L);
        assertThat(response.email()).isEqualTo("user@example.com");
        assertThat(response.nickname()).isEqualTo("사용자");
        assertThat(response.toString()).doesNotContain("hash-fixture");
        verify(repository).findById(7L);
    }
    @Test @DisplayName("인증 이후 회원이 사라졌으면 401 오류로 처리한다")
    void missingMember() {
        var repository=mock(MemberRepository.class);
        when(repository.findById(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> new MemberQueryService(repository).getMyInfo(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(CommonErrorCode.UNAUTHORIZED));
    }
}
