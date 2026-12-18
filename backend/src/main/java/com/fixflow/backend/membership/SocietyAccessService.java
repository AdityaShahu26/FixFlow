package com.fixflow.backend.membership;

import com.fixflow.backend.exception.SocietyAccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class SocietyAccessService {

    private  final SocietyMembershipRepository  membershipRepository;

    public SocietyAccessService(SocietyMembershipRepository  membershipRepository){
        this.membershipRepository = membershipRepository;


    }

    public void requireActiveManager(Long userId , Long societyId){

        boolean isActiveManager = membershipRepository
                .existsByUserIdAndSocietyIdAndRoleAndStatus(
                        userId,
                        societyId,
                        MembershipRole.SOCIETY_MANAGER,
                        MembershipStatus.ACTIVE
                );

        if(!isActiveManager){
            throw new SocietyAccessDeniedException("You do not have access to this society");
        }
    }

    public SocietyMembership requireActiveMember(Long userId, Long societyId) {
        return membershipRepository
                .findByUserIdAndSocietyIdAndStatus(userId, societyId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new SocietyAccessDeniedException(
                        "You do not have access to this society"));
    }

}
