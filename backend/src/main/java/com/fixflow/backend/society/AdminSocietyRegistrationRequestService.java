package com.fixflow.backend.society;

import com.fixflow.backend.exception.RegistrationRequestAlreadyReviewedException;
import com.fixflow.backend.exception.RegistrationRequestNotFoundException;
import com.fixflow.backend.exception.SocietyRegistrationNumberExistsException;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.membership.SocietyMembershipRepository;
import com.fixflow.backend.platform.PlatformAdmin;
import com.fixflow.backend.platform.PlatformAdminRepository;
import com.fixflow.backend.society.dto.AdminSocietyRegistrationRequestResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.Instant;
import java.util.List;

@Service
public class AdminSocietyRegistrationRequestService {

    private final SocietyRegistrationRequestRepository requestRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMembershipRepository membershipRepository;
    private final PlatformAdminRepository platformAdminRepository;

    public AdminSocietyRegistrationRequestService(
            SocietyRegistrationRequestRepository requestRepository,
            SocietyRepository societyRepository,
            SocietyMembershipRepository membershipRepository,
            PlatformAdminRepository platformAdminRepository) {
        this.requestRepository = requestRepository;
        this.societyRepository = societyRepository;
        this.membershipRepository = membershipRepository;
        this.platformAdminRepository = platformAdminRepository;
    }

    @Transactional
    public AdminSocietyRegistrationRequestResponse reject(
            Long requestId, Long adminUserId, String reason) {

        // 1. Load and lock the request
        SocietyRegistrationRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new RegistrationRequestNotFoundException(
                        "Society registration request not found"));

        // 2. Only a pending request can be rejected
        if (request.getStatus() != RegistrationRequestStatus.PENDING) {
            throw new RegistrationRequestAlreadyReviewedException(
                    "This request has already been reviewed");
        }

        // 3. Mark it rejected. No society or membership is created
        PlatformAdmin admin = platformAdminRepository.getReferenceById(adminUserId);
        request.reject(admin, reason.trim());

        return AdminSocietyRegistrationRequestResponse.from(request);
    }

    @Transactional(readOnly = true)
    public List<AdminSocietyRegistrationRequestResponse> listByStatus(
            RegistrationRequestStatus status) {

        return requestRepository.findByStatusOrderByCreatedAtAsc(status)
                .stream()
                .map(AdminSocietyRegistrationRequestResponse::from)
                .toList();
    }
    @Transactional
    public AdminSocietyRegistrationRequestResponse approve(Long requestId, Long adminUserId) {

        // 1. Load and lock the request
        SocietyRegistrationRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new RegistrationRequestNotFoundException(
                        "Society registration request not found"));

        // 2. Only a pending request can be approved
        if (request.getStatus() != RegistrationRequestStatus.PENDING) {
            throw new RegistrationRequestAlreadyReviewedException(
                    "This request has already been reviewed");
        }

        // 3. Registration number must not belong to a society by now
        String registrationNumber = request.getRegistrationNumber();
        if (registrationNumber != null
                && societyRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw new SocietyRegistrationNumberExistsException(
                    "A society with this registration number is already registered");
        }

        // 4. Create the society
        Society society = new Society(
                request.getName(),
                registrationNumber,
                request.getAddress(),
                request.getCity(),
                request.getState(),
                request.getPostalCode()
        );

        try {
            society = societyRepository.saveAndFlush(society);
        } catch (DataIntegrityViolationException e) {
            // Another approval claimed the number between our check and the insert
            throw new SocietyRegistrationNumberExistsException(
                    "A society with this registration number is already registered");
        }

        // 5. Make the requester the first active manager
        SocietyMembership membership = new SocietyMembership(
                request.getRequestedBy(),
                society,
                MembershipRole.SOCIETY_MANAGER,
                MembershipStatus.ACTIVE
        );
        membership.setJoinedAt(Instant.now());
        membershipRepository.save(membership);

        // 6. Mark the request approved
        PlatformAdmin admin = platformAdminRepository.getReferenceById(adminUserId);
        request.approve(admin, society);

        return AdminSocietyRegistrationRequestResponse.from(request);
    }
}