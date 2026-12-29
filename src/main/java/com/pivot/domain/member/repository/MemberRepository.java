package com.pivot.domain.member.repository;

import com.pivot.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
    java.util.Optional<Member> findByEmail(String email);
    boolean existsByEmail(String email);
}
