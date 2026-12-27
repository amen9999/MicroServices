package com.library.member.service;

import com.library.member.dto.MemberRequest;
import com.library.member.entity.Member;
import com.library.member.exception.ConflictException;
import com.library.member.exception.NotFoundException;
import com.library.member.repository.MemberRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemberService {

    private final MemberRepository members;

    public MemberService(MemberRepository members) {
        this.members = members;
    }

    public List<Member> findAll() {
        return members.findAll(Sort.by("id"));
    }

    public Member find(Long id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member " + id + " not found"));
    }

    public Member add(MemberRequest request) {
        if (members.existsByEmail(request.email())) {
            throw emailAlreadyUsed();
        }
        try {
            return members.save(new Member(request.name(), request.email()));
        } catch (DataIntegrityViolationException e) {
            // Two requests with the same email arrived at the same time
            throw emailAlreadyUsed();
        }
    }

    private static ConflictException emailAlreadyUsed() {
        return new ConflictException("A member already uses this email");
    }
}
