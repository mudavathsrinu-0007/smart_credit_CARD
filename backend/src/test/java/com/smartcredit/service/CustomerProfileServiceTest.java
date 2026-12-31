package com.smartcredit.service;

import com.smartcredit.dto.response.CustomerProfileResponse;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.CreditScore;
import com.smartcredit.entity.Customer;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.enums.CardType;
import com.smartcredit.enums.EmploymentType;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.repository.CreditScoreRepository;
import com.smartcredit.repository.CustomerAccountRepository;
import com.smartcredit.repository.CustomerRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.CustomerTokenPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerAccountRepository customerAccountRepository;

    @Mock
    private CreditScoreRepository creditScoreRepository;

    @Mock
    private CreditCardRepository creditCardRepository;

    private CustomerProfileService customerProfileService;

    @BeforeEach
    void setUp() {
        var protection = new CredentialProtectionService("test-pepper", "test-lookup-key");
        customerProfileService = new CustomerProfileService(
            customerRepository,
            customerAccountRepository,
            creditScoreRepository,
            creditCardRepository,
            protection
        );
    }

    @Test
    void returnsSafeProfileWithMaskedCardNumber() {
        Customer customer = new Customer();
        customer.setId(10L);
        customer.setFullName("Alex Mercer");
        customer.setEmail("alex@example.test");
        customer.setPhone("5551234567");
        customer.setEmploymentType(EmploymentType.EMPLOYED);
        customer.setEmployerName("Acme Corp");

        CreditScore score = new CreditScore();
        score.setScore(500);

        CreditCard card = new CreditCard();
        card.setId(1L);
        card.setCustomer(customer);
        card.setLastFour("9876");
        card.setCardType(CardType.PLATINUM);
        card.setCreditLimit(new BigDecimal("40000.00"));
        card.setStatus(CardStatus.ACTIVE);
        card.setActivatedAt(Instant.now());

        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(creditScoreRepository.findByCustomerId(10L)).thenReturn(Optional.of(score));
        when(creditCardRepository.findByCustomerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(card));

        CustomerProfileResponse profile = customerProfileService.getProfile(new CustomerTokenPrincipal(10L, 1L, 0L));

        assertEquals("Alex Mercer", profile.fullName());
        assertEquals(500, profile.creditScore());
        assertEquals(1, profile.cards().size());
        assertEquals("Alex Mercer", profile.cards().get(0).cardholderName());
        assertEquals("•••• •••• •••• 9876", profile.cards().get(0).maskedCardNumber());
        assertEquals(CardStatus.ACTIVE, profile.cards().get(0).status());
    }
}
