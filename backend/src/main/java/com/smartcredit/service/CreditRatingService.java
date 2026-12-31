package com.smartcredit.service;

import com.smartcredit.entity.CreditScore;
import com.smartcredit.entity.Customer;
import com.smartcredit.repository.CreditScoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Service
public class CreditRatingService {

    private static final Logger log = LoggerFactory.getLogger(CreditRatingService.class);
    private static final BigDecimal HIGH_SALARY_THRESHOLD = new BigDecimal("200000");
    private static final BigDecimal MID_SALARY_THRESHOLD = new BigDecimal("50000");

    private final CreditScoreRepository creditScoreRepository;

    public CreditRatingService(CreditScoreRepository creditScoreRepository) {
        this.creditScoreRepository = creditScoreRepository;
    }

    /**
     * Retrieves an existing customer credit score if saved; otherwise calculates and persists
     * the score using the agreed precedence (card count >= 2 takes precedence over salary bands).
     */
    @Transactional
    public int getOrCalculateScore(Customer customer) {
        Optional<CreditScore> existing = creditScoreRepository.findByCustomerId(customer.getId());
        if (existing.isPresent()) {
            int score = existing.get().getScore();
            log.info("Reused existing credit score for customerId={} score={}", customer.getId(), score);
            return score;
        }

        int calculatedScore = calculateScore(customer.getAnnualSalary(), customer.getExistingCardCount());
        CreditScore creditScore = new CreditScore();
        creditScore.setCustomer(customer);
        creditScore.setScore(calculatedScore);
        creditScore.setCalculatedAt(Instant.now());
        creditScoreRepository.save(creditScore);

        log.info("Calculated and saved credit score for customerId={} score={}", customer.getId(), calculatedScore);
        return calculatedScore;
    }

    public int calculateScore(BigDecimal annualSalary, int existingCardCount) {
        if (existingCardCount >= 2) {
            return 300;
        }
        if (annualSalary.compareTo(HIGH_SALARY_THRESHOLD) > 0) {
            return 500;
        }
        if (annualSalary.compareTo(MID_SALARY_THRESHOLD) >= 0) {
            return 150;
        }
        return 50;
    }
}
