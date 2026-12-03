package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Report;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, String> {

    // For the admin list: the people and the car come in the same query, not one query per report
    @EntityGraph(attributePaths = {"reporter", "reportedAccount", "reportedAccount.customer", "car", "handledBy"})
    Page<Report> findByStatusOrderByCreatedAtDescIdAsc(ReportStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"reporter", "reportedAccount", "reportedAccount.customer", "car", "handledBy"})
    Page<Report> findAllByOrderByCreatedAtDescIdAsc(Pageable pageable);

    long countByStatus(ReportStatus status);

    // Whether this reporter already has an open report about the same car, or about the same seller
    boolean existsByReporterIdAndReportedAccountIdAndCarIdAndStatus(String reporterId, String reportedAccountId,
                                                                    String carId, ReportStatus status);

    boolean existsByReporterIdAndReportedAccountIdAndCarIsNullAndStatus(String reporterId, String reportedAccountId,
                                                                        ReportStatus status);
}
