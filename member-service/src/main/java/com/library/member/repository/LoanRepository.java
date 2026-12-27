package com.library.member.repository;

import com.library.member.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByMemberIdOrderById(Long memberId);

    Optional<Loan> findByIdAndMemberId(Long id, Long memberId);

    boolean existsByBookId(Long bookId);
}
