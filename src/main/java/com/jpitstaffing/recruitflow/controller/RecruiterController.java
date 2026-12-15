package com.jpitstaffing.recruitflow.controller;

import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import com.jpitstaffing.recruitflow.dto.TextExtractRequest;
import com.jpitstaffing.recruitflow.service.RecruiterService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Extracts recruiter details from any pasted job text. */
@RestController
@RequestMapping("/api/recruiters")
public class RecruiterController {

    private final RecruiterService recruiterService;

    public RecruiterController(RecruiterService recruiterService) {
        this.recruiterService = recruiterService;
    }

    @PostMapping("/extract")
    public RecruiterInfo extract(@Valid @RequestBody TextExtractRequest request) {
        return recruiterService.extractFromText(request);
    }
}
