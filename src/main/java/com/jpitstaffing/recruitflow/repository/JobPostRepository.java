package com.jpitstaffing.recruitflow.repository;

import com.jpitstaffing.recruitflow.entity.JobPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

public interface JobPostRepository extends JpaRepository<JobPost, Long> {

    boolean existsByActivityId(String activityId);

    boolean existsByPostUrl(String postUrl);

    boolean existsByActivityIdAndIdNot(String activityId, Long id);

    boolean existsByPostUrlAndIdNot(String postUrl, Long id);

    List<JobPost> findAllByOrderByPostedAtDesc();

    /** All activity IDs already stored; used to detect duplicates in bulk imports. */
    @Query("select j.activityId from JobPost j")
    Set<String> findAllActivityIds();

    /** All (normalised) post URLs already stored; used to detect duplicates in bulk imports. */
    @Query("select j.postUrl from JobPost j")
    Set<String> findAllPostUrls();
}
