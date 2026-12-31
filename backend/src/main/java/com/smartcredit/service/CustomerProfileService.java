package com.smartcredit.service;

import com.smartcredit.dto.response.CustomerCardSummary;
import com.smartcredit.dto.response.CustomerProfileResponse;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.CreditScore;
import com.smartcredit.entity.Customer;
import com.smartcredit.entity.CustomerAccount;
import com.smartcredit.exception.ResourceNotFoundException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.repository.CreditScoreRepository;
import com.smartcredit.repository.CustomerAccountRepository;
import com.smartcredit.repository.CustomerRepository;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.CustomerTokenPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerProfileService {

    private final CustomerRepository customerRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final CreditScoreRepository creditScoreRepository;
    private final CreditCardRepository creditCardRepository;
    private final CredentialProtectionService credentialProtectionService;

    public CustomerProfileService(
        CustomerRepository customerRepository,
        CustomerAccountRepository customerAccountRepository,
        CreditScoreRepository creditScoreRepository,
        CreditCardRepository creditCardRepository,
        CredentialProtectionService credentialProtectionService
    ) {
        this.customerRepository = customerRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.creditScoreRepository = creditScoreRepository;
        this.creditCardRepository = creditCardRepository;
        this.credentialProtectionService = credentialProtectionService;
    }

    /** Returns safe profile details and masked cards scoped strictly to the authenticated customer. */
    @Transactional(readOnly = true)
    public CustomerProfileResponse getProfile(CustomerTokenPrincipal principal) {
        Customer customer = customerRepository.findById(principal.customerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found."));
        return buildProfileFromCustomer(customer);
    }

    /** Returns safe profile details and masked cards for an authenticated CustomerAccount. */
    @Transactional(readOnly = true)
    public CustomerProfileResponse getProfileForAccount(AccountTokenPrincipal principal) {
        CustomerAccount account = customerAccountRepository.findById(principal.accountId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));

        if (account.getCustomer() == null) {
            return new CustomerProfileResponse(
                account.getFullName(),
                account.getEmail(),
                null,
                null,
                null,
                null,
                List.of()
            );
        }
        return buildProfileFromCustomer(account.getCustomer());
    }

    @Transactional(readOnly = true)
    public List<CustomerCardSummary> getMyCards(CustomerTokenPrincipal principal) {
        return getCardsForCustomer(principal.customerId());
    }

    @Transactional(readOnly = true)
    public List<CustomerCardSummary> getMyCardsForAccount(AccountTokenPrincipal principal) {
        CustomerAccount account = customerAccountRepository.findById(principal.accountId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer account not found."));
        if (account.getCustomer() == null) {
            return List.of();
        }
        return getCardsForCustomer(account.getCustomer().getId());
    }

    private CustomerProfileResponse buildProfileFromCustomer(Customer customer) {
        Integer score = creditScoreRepository.findByCustomerId(customer.getId())
            .map(CreditScore::getScore)
            .orElse(null);

        List<CustomerCardSummary> cards = getCardsForCustomer(customer.getId());

        return new CustomerProfileResponse(
            customer.getFullName(),
            customer.getEmail(),
            customer.getPhone(),
            customer.getEmploymentType(),
            customer.getEmployerName(),
            score,
            cards
        );
    }

    private List<CustomerCardSummary> getCardsForCustomer(Long customerId) {
        return creditCardRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
            .map(this::toCardSummary)
            .toList();
    }

    private CustomerCardSummary toCardSummary(CreditCard card) {
        return new CustomerCardSummary(
            card.getId(),
            card.getCustomer().getFullName(),
            credentialProtectionService.maskCardNumber(card.getLastFour()),
            card.getCardType(),
            card.getCreditLimit(),
            card.getStatus(),
            card.getActivatedAt()
        );
    }
}
