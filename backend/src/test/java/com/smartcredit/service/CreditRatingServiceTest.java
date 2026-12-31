package com.smartcredit.service;

import com.smartcredit.entity.CreditScore;
import com.smartcredit.entity.Customer;
import com.smartcredit.repository.CreditScoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditRatingServiceTest {

    @Mock
    private CreditScoreRepository creditScoreRepository;

    @InjectMocks
    private CreditRatingService creditRatingService;

    @ParameterizedTest
    @CsvSource({
        "200001.00, 0, 500",
        "200000.00, 0, 150",
        "50000.00,  0, 150",
        "49999.99,  0, 50",
        "250000.00, 2, 300",
        "10000.00,  2, 300",
        "250000.00, 1, 500"
    })
    void calculatesExpectedScoreForPrecedenceAndBoundaries(String salary, int cards, int expectedScore) {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setAnnualSalary(new BigDecimal(salary));
        customer.setExistingCardCount(cards);

        when(creditScoreRepository.findByCustomerId(1L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        int actual = creditRatingService.getOrCalculateScore(customer);

        assertEquals(expectedScore, actual);
        verify(creditScoreRepository).save(any(CreditScore.class));
    }

    @Test
    void reusesExistingScoreWithoutRecalculation() {
        Customer customer = new Customer();
        customer.setId(7L);
        customer.setAnnualSalary(new BigDecimal("250000.00"));
        customer.setExistingCardCount(0);

        CreditScore saved = new CreditScore();
        saved.setCustomer(customer);
        saved.setScore(150);

        when(creditScoreRepository.findByCustomerId(7L)).thenReturn(Optional.of(saved));

        int actual = creditRatingService.getOrCalculateScore(customer);

        assertEquals(150, actual);
        verify(creditScoreRepository, never()).save(any());
    }
}
