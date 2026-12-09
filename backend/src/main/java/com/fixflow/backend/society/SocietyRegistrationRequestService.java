package com.fixflow.backend.society;

import com.fixflow.backend.exception.PendingRegistrationRequestExistsException;
import com.fixflow.backend.exception.SocietyRegistrationNumberExistsException;
import com.fixflow.backend.society.dto.CreateSocietyRegistrationRequest;
import com.fixflow.backend.society.dto.MySocietyRegistrationRequestResponse;
import com.fixflow.backend.society.dto.SocietyRegistrationRequestResponse;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SocietyRegistrationRequestService {

    private final SocietyRegistrationRequestRepository requestRepository;
    private final SocietyRepository societyRepository;
    private final UserRepository userRepository;

    public SocietyRegistrationRequestService(
            SocietyRegistrationRequestRepository requestRepository,
            SocietyRepository societyRepository,
            UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.societyRepository = societyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SocietyRegistrationRequestResponse submit(
            Long requesterId,
            CreateSocietyRegistrationRequest request) {

        // 1. Normalize input
        String name = request.name().trim();
        String address = request.address().trim();
        String city = request.city().trim();
        String state = request.state().trim();
        String postalCode = request.postalCode().trim();
        String registrationNumber = normalizeOptional(request.registrationNumber());

        // 2. One pending request per user
        if (requestRepository.existsByRequestedByIdAndStatus(
                requesterId, RegistrationRequestStatus.PENDING)) {
            throw new PendingRegistrationRequestExistsException(
                    "You already have a pending society registration request");
        }

        // 3. Registration number must not belong to an existing society
        if (registrationNumber != null
                && societyRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw new SocietyRegistrationNumberExistsException(
                    "A society with this registration number is already registered");
        }

        // 4. Build and save the request (requester comes from the session, never the body)
        User requester = userRepository.getReferenceById(requesterId);

        SocietyRegistrationRequest registrationRequest = new SocietyRegistrationRequest(
                requester, name, registrationNumber, address, city, state, postalCode);

        try {
            SocietyRegistrationRequest saved = requestRepository.saveAndFlush(registrationRequest);
            return SocietyRegistrationRequestResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            // Two simultaneous submissions both passed step 2; the partial unique index caught it
            throw new PendingRegistrationRequestExistsException(
                    "You already have a pending society registration request");
        }
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
    @Transactional(readOnly = true)
    public List<MySocietyRegistrationRequestResponse> findMine(Long requesterId) {
        return requestRepository.findByRequestedByIdOrderByCreatedAtDesc(requesterId)
                .stream()
                .map(MySocietyRegistrationRequestResponse::from)
                .toList();
    }

}