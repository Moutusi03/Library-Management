package com.example.library_management.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "system_settings")
@Getter
@NoArgsConstructor
public class SystemSetting {

    public static final int SINGLETON_ID = 1;

    @Id
    @Column(name = "id", nullable = false)
    private Integer id = SINGLETON_ID;

    @Column(name = "default_loan_days", nullable = false)
    private int defaultLoanDays = 14;

    @Column(name = "max_active_loans_per_student", nullable = false)
    private int maxActiveLoansPerStudent = 3;

    @Column(name = "allow_self_registration", nullable = false)
    private boolean allowSelfRegistration = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private Profile updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public SystemSetting(int defaultLoanDays, int maxActiveLoansPerStudent, boolean allowSelfRegistration) {
        updatePolicy(defaultLoanDays, maxActiveLoansPerStudent, allowSelfRegistration, null, Instant.now());
    }

    public void updatePolicy(
            int defaultLoanDays,
            int maxActiveLoansPerStudent,
            boolean allowSelfRegistration,
            Profile updatedBy,
            Instant now
    ) {
        if (defaultLoanDays < 1 || defaultLoanDays > 365) {
            throw new IllegalArgumentException("defaultLoanDays must be between 1 and 365");
        }
        if (maxActiveLoansPerStudent < 1 || maxActiveLoansPerStudent > 50) {
            throw new IllegalArgumentException("maxActiveLoansPerStudent must be between 1 and 50");
        }
        this.id = SINGLETON_ID;
        this.defaultLoanDays = defaultLoanDays;
        this.maxActiveLoansPerStudent = maxActiveLoansPerStudent;
        this.allowSelfRegistration = allowSelfRegistration;
        this.updatedBy = updatedBy;
        this.updatedAt = now != null ? now : Instant.now();
    }
}
