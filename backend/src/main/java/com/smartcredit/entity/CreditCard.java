package com.smartcredit.entity;

import com.smartcredit.enums.CardStatus;
import com.smartcredit.enums.CardType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "credit_cards",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_card_application", columnNames = {"application_id"}),
        @UniqueConstraint(name = "uk_card_number_fingerprint", columnNames = {"card_number_fingerprint"})
    },
    indexes = {
        @Index(name = "idx_card_customer", columnList = "customer_id")
    }
)
public class CreditCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, foreignKey = @ForeignKey(name = "fk_card_application"))
    private CreditApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_card_customer"))
    private Customer customer;

    @Column(name = "card_number_fingerprint", nullable = false, length = 128)
    private String cardNumberFingerprint;

    @Column(name = "last_four", nullable = false, length = 4)
    private String lastFour;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_type", nullable = false, length = 20)
    private CardType cardType;

    @Column(name = "credit_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "pin_verifier", nullable = false, length = 120)
    private String pinVerifier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CardStatus status;

    @Column(name = "temporary_pin_expires_at")
    private Instant temporaryPinExpiresAt;

    @Column(name = "failed_attempts", nullable = false)
    private Integer failedAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "setup_token_version", nullable = false)
    private Long setupTokenVersion = 0L;

    @Column(name = "customer_token_version")
    private Long customerTokenVersion = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (failedAttempts == null) {
            failedAttempts = 0;
        }
        if (setupTokenVersion == null) {
            setupTokenVersion = 0L;
        }
        if (customerTokenVersion == null) {
            customerTokenVersion = 0L;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public CreditApplication getApplication() {
        return application;
    }

    public void setApplication(CreditApplication application) {
        this.application = application;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public String getCardNumberFingerprint() {
        return cardNumberFingerprint;
    }

    public void setCardNumberFingerprint(String cardNumberFingerprint) {
        this.cardNumberFingerprint = cardNumberFingerprint;
    }

    public String getLastFour() {
        return lastFour;
    }

    public void setLastFour(String lastFour) {
        this.lastFour = lastFour;
    }

    public CardType getCardType() {
        return cardType;
    }

    public void setCardType(CardType cardType) {
        this.cardType = cardType;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    public String getPinVerifier() {
        return pinVerifier;
    }

    public void setPinVerifier(String pinVerifier) {
        this.pinVerifier = pinVerifier;
    }

    public CardStatus getStatus() {
        return status;
    }

    public void setStatus(CardStatus status) {
        this.status = status;
    }

    public Instant getTemporaryPinExpiresAt() {
        return temporaryPinExpiresAt;
    }

    public void setTemporaryPinExpiresAt(Instant temporaryPinExpiresAt) {
        this.temporaryPinExpiresAt = temporaryPinExpiresAt;
    }

    public Integer getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(Integer failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public Long getSetupTokenVersion() {
        return setupTokenVersion;
    }

    public void setSetupTokenVersion(Long setupTokenVersion) {
        this.setupTokenVersion = setupTokenVersion;
    }

    public Long getCustomerTokenVersion() {
        return customerTokenVersion == null ? 0L : customerTokenVersion;
    }

    public void setCustomerTokenVersion(Long customerTokenVersion) {
        this.customerTokenVersion = customerTokenVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getActivatedAt() {
        return activatedAt;
    }

    public void setActivatedAt(Instant activatedAt) {
        this.activatedAt = activatedAt;
    }
}
