package com.jpitstaffing.recruitflow.config;

import com.jpitstaffing.recruitflow.service.DuplicateDetector;
import com.jpitstaffing.recruitflow.service.FollowUpTemplate;
import com.jpitstaffing.recruitflow.service.IntroductionTemplate;
import com.jpitstaffing.recruitflow.service.JobFilter;
import com.jpitstaffing.recruitflow.service.OutreachSignature;
import com.jpitstaffing.recruitflow.service.OutreachTemplate;
import com.jpitstaffing.recruitflow.service.RecruiterExtractor;
import com.jpitstaffing.recruitflow.service.UsLocationMatcher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

/**
 * Registers the plain-Java helper classes as Spring beans. They have no Spring annotations on purpose,
 * so they can be created with "new" in unit tests.
 */
@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public UsLocationMatcher usLocationMatcher() {
        return new UsLocationMatcher();
    }

    @Bean
    public JobFilter jobFilter(Clock clock, UsLocationMatcher usLocationMatcher,
                               @Value("${recruitflow.filter.default-hours-back:24}") int defaultHoursBack,
                               @Value("${recruitflow.filter.excluded-keywords}") List<String> excludedKeywords) {
        return new JobFilter(clock, defaultHoursBack, excludedKeywords, usLocationMatcher);
    }

    @Bean
    public DuplicateDetector duplicateDetector() {
        return new DuplicateDetector();
    }

    @Bean
    public RecruiterExtractor recruiterExtractor() {
        return new RecruiterExtractor();
    }

    @Bean
    public OutreachSignature outreachSignature(
            @Value("${recruitflow.outreach.sender-name:Recruitment Team}") String senderName,
            @Value("${recruitflow.outreach.sender-company:JP IT Staffing LLC}") String senderCompany) {
        return new OutreachSignature(senderName, senderCompany);
    }

    @Bean
    public OutreachTemplate introductionTemplate(OutreachSignature signature) {
        return new IntroductionTemplate(signature);
    }

    @Bean
    public OutreachTemplate followUpTemplate(OutreachSignature signature) {
        return new FollowUpTemplate(signature);
    }
}
