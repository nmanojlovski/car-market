package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

// A user telling the admins that another user, or one of their listings, is a problem. The database keeps the
// report when the reporter or the car is deleted (those become empty), and drops it with the reported account.
@Getter
@Setter
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "report")
public class Report extends BaseModel {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private Account reporter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_account_id", nullable = false)
    private Account reportedAccount;

    // The listing the report is about, if any
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "car_id")
    private Car car;

    // The car as it was when reported ("2019 Škoda Octavia Combi"), still there after the car is deleted
    @Column(name = "car_title")
    private String carTitle;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportReason reason;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportStatus status = ReportStatus.OPEN;

    // The admin who resolved or dismissed it, and when
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by_id")
    private Account handledBy;

    @Column(name = "handled_at")
    private Instant handledAt;
}
