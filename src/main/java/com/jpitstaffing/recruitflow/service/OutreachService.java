package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.EmailDraftResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.dto.OutreachRequest;
import com.jpitstaffing.recruitflow.entity.OutreachLog;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.CandidateRepository;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import com.jpitstaffing.recruitflow.repository.OutreachLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds recruiter outreach e-mails from a candidate and a job. Sending is SIMULATED: the e-mail is only stored in
 * the outreach log, never delivered.
 */
@Service
public class OutreachService {

    private final CandidateRepository candidateRepository;
    private final JobPostRepository jobRepository;
    private final OutreachLogRepository outreachLogRepository;
    private final Map<String, OutreachTemplate> templatesByType;

    public OutreachService(CandidateRepository candidateRepository, JobPostRepository jobRepository,
                           OutreachLogRepository outreachLogRepository, List<OutreachTemplate> templates) {
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.outreachLogRepository = outreachLogRepository;
        this.templatesByType = templates.stream()
                .collect(Collectors.toMap(template -> template.type().toUpperCase(Locale.ROOT),
                        Function.identity(), (first, second) -> first, LinkedHashMap::new));
    }

    /** Previews the e-mail. Nothing is saved or sent. */
    @Transactional(readOnly = true)
    public EmailDraftResponse createDraft(OutreachRequest request) {
        OutreachTemplate template = findTemplate(request.templateType());
        CandidateResponse candidate = EntityMapper.toResponse(candidateRepository.findById(request.candidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate", request.candidateId())));
        JobPostResponse job = EntityMapper.toResponse(jobRepository.findById(request.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job post", request.jobId())));

        String recipient = TextUtils.trimToNull(job.recruiterEmail());
        if (recipient == null) {
            throw new InvalidRequestException("Job " + job.id() + " has no recruiter e-mail. "
                    + "Add recruiterEmail to the job or include an e-mail address in its description.");
        }
        return new EmailDraftResponse(null, candidate.id(), job.id(), template.type(), recipient,
                template.subject(candidate, job), template.body(candidate, job), "DRAFT", null,
                "Draft only - nothing was sent.");
    }

    /** "Sends" the e-mail by storing it in the outreach log. A candidate can only be submitted once per job. */
    @Transactional
    public EmailDraftResponse simulateSend(OutreachRequest request) {
        EmailDraftResponse draft = createDraft(request);
        if (outreachLogRepository.existsByCandidateIdAndJobId(draft.candidateId(), draft.jobId())) {
            throw new DuplicateResourceException("Candidate " + draft.candidateId()
                    + " has already been submitted to job " + draft.jobId());
        }
        OutreachLog log = new OutreachLog();
        log.setCandidateId(draft.candidateId());
        log.setJobId(draft.jobId());
        log.setTemplateType(draft.templateType());
        log.setRecipientEmail(draft.to());
        log.setSubject(draft.subject());
        log.setBody(draft.body());
        log.setStatus(OutreachLog.STATUS_SIMULATED_SENT);
        return EntityMapper.toResponse(outreachLogRepository.save(log));
    }

    @Transactional(readOnly = true)
    public List<EmailDraftResponse> findLog() {
        return outreachLogRepository.findAllByOrderBySentAtDesc().stream()
                .map(EntityMapper::toResponse)
                .toList();
    }

    private OutreachTemplate findTemplate(String requestedType) {
        String type = TextUtils.trimToNull(requestedType);
        String key = type == null ? IntroductionTemplate.TYPE : type.toUpperCase(Locale.ROOT);
        OutreachTemplate template = templatesByType.get(key);
        if (template == null) {
            throw new InvalidRequestException("Unknown templateType '" + requestedType
                    + "'. Available types: " + String.join(", ", templatesByType.keySet()));
        }
        return template;
    }
}
