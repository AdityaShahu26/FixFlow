package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.MySocietyMembershipResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MembershipService {

    private final SocietyMembershipRepository membershipRepository;

    public MembershipService(SocietyMembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<MySocietyMembershipResponse> findMySocieties(Long userId) {
        return membershipRepository.findByUserIdOrderBySocietyNameAsc(userId)
                .stream()
                .map(MySocietyMembershipResponse::from)
                .toList();
    }
}