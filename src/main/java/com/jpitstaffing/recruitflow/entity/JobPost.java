package com.jpitstaffing.recruitflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * A LinkedIn-style job post. The activity ID and the (normalised) post URL are unique,
 * which is how duplicate posts are prevented at database level.
 */
@Entity
@Table(name = "job_posts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_job_activity_id", columnNames = "activity_id"),
                @UniqueConstraint(name = "uk_job_post_url", columnNames = "post_url")
        })
public class JobPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "activity_id", nullable = false, length = 64)
    private String activityId;

    @Column(name = "post_url", nullable = false, length = 500)
    private String postUrl;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "posted_at", nullable = false)
    private Instant postedAt;

    @Column(name = "recruiter_name", length = 120)
    private String recruiterName;

    @Column(name = "recruiter_company", length = 120)
    private String recruiterCompany;

    @Column(name = "recruiter_email", length = 180)
    private String recruiterEmail;

    @Column(name = "recruiter_linkedin_url", length = 300)
    private String recruiterLinkedInUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getActivityId() {
        return activityId;
    }

    public void setActivityId(String activityId) {
        this.activityId = activityId;
    }

    public String getPostUrl() {
        return postUrl;
    }

    public void setPostUrl(String postUrl) {
        this.postUrl = postUrl;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getPostedAt() {
        return postedAt;
    }

    public void setPostedAt(Instant postedAt) {
        this.postedAt = postedAt;
    }

    public String getRecruiterName() {
        return recruiterName;
    }

    public void setRecruiterName(String recruiterName) {
        this.recruiterName = recruiterName;
    }

    public String getRecruiterCompany() {
        return recruiterCompany;
    }

    public void setRecruiterCompany(String recruiterCompany) {
        this.recruiterCompany = recruiterCompany;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }

    public void setRecruiterEmail(String recruiterEmail) {
        this.recruiterEmail = recruiterEmail;
    }

    public String getRecruiterLinkedInUrl() {
        return recruiterLinkedInUrl;
    }

    public void setRecruiterLinkedInUrl(String recruiterLinkedInUrl) {
        this.recruiterLinkedInUrl = recruiterLinkedInUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
