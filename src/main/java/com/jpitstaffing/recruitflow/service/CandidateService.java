package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateRequest;
import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.entity.Candidate;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.CandidateRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Business logic for candidate profiles: create, read, update, delete. */
@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;

    public CandidateService(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Transactional
    public CandidateResponse create(CandidateRequest request) {
        String email = TextUtils.normalizeEmail(request.email());
        if (candidateRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("A candidate with email '" + email + "' already exists");
        }
        Candidate candidate = new Candidate();
        applyRequest(candidate, request, email);
        return EntityMapper.toResponse(candidateRepository.save(candidate));
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> findAll() {
        return candidateRepository.findAll(Sort.by("fullName")).stream()
                .map(EntityMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CandidateResponse findById(Long id) {
        return EntityMapper.toResponse(getCandidate(id));
    }

    @Transactional
    public CandidateResponse update(Long id, CandidateRequest request) {
        Candidate candidate = getCandidate(id);
        String email = TextUtils.normalizeEmail(request.email());
        if (candidateRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException("Another candidate already uses email '" + email + "'");
        }
        applyRequest(candidate, request, email);
        return EntityMapper.toResponse(candidateRepository.save(candidate));
    }

    @Transactional
    public void delete(Long id) {
        candidateRepository.delete(getCandidate(id));
    }

    private Candidate getCandidate(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", id));
    }

    private void applyRequest(Candidate candidate, CandidateRequest request, String email) {
        candidate.setFullName(request.fullName().trim());
        candidate.setEmail(email);
        candidate.setPhone(TextUtils.trimToNull(request.phone()));
        candidate.setPrimaryRole(request.primaryRole().trim());
        candidate.setYearsOfExperience(request.yearsOfExperience());
        candidate.setWorkAuthorization(TextUtils.trimToNull(request.workAuthorization()));
        candidate.setCurrentLocation(TextUtils.trimToNull(request.currentLocation()));
        candidate.setSkills(cleanSkills(request.skills()));
    }

    /** Trims skills, drops blanks and removes case-insensitive duplicates while keeping the original order. */
    static Set<String> cleanSkills(Set<String> skills) {
        if (skills == null) {
            return new LinkedHashSet<>();
        }
        Map<String, String> byLowerCase = skills.stream()
                .map(TextUtils::trimToNull)
                .filter(skill -> skill != null)
                .collect(Collectors.toMap(skill -> skill.toLowerCase(Locale.ROOT), Function.identity(),
                        (first, second) -> first, LinkedHashMap::new));
        return new LinkedHashSet<>(byLowerCase.values());
    }
}
