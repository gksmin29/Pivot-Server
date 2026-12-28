package com.pivot.domain.member.dto;

import com.pivot.domain.member.entity.Member;

public record MemberResponse(Long id, String email, String nickname) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getEmail(), member.getNickname());
    }
}
