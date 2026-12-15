package com.jpitstaffing.recruitflow.controller;

import com.jpitstaffing.recruitflow.dto.EmailDraftResponse;
import com.jpitstaffing.recruitflow.dto.OutreachRequest;
import com.jpitstaffing.recruitflow.service.OutreachService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Outreach e-mail drafts and simulated sending (no real e-mail is ever sent). */
@RestController
@RequestMapping("/api/outreach")
public class OutreachController {

    private final OutreachService outreachService;

    public OutreachController(OutreachService outreachService) {
        this.outreachService = outreachService;
    }

    @PostMapping("/draft")
    public EmailDraftResponse draft(@Valid @RequestBody OutreachRequest request) {
        return outreachService.createDraft(request);
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.CREATED)
    public EmailDraftResponse simulateSend(@Valid @RequestBody OutreachRequest request) {
        return outreachService.simulateSend(request);
    }

    @GetMapping("/log")
    public List<EmailDraftResponse> log() {
        return outreachService.findLog();
    }
}
