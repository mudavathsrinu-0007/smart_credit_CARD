package com.smartcredit.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "credit_scores",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_credit_score_customer", columnNames = {"customer_id"})
    }
)
public class CreditScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_credit_score_customer"))
    private Customer customer;

    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt;

    @PrePersist
    void onCreate() {
        if (calculatedAt == null) {
            calculatedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(Instant calculatedAt) {
        this.calculatedAt = calculatedAt;
    }
}
