package com.smartcredit.service;

import com.smartcredit.dto.request.ApplicationRequest;
import com.smartcredit.dto.response.ApplicationResponse;
import com.smartcredit.dto.response.ApplicationSummaryResponse;
import com.smartcredit.entity.CreditApplication;
import com.smartcredit.entity.Customer;
import com.smartcredit.entity.CustomerAccount;
import com.smartcredit.enums.ApplicationStatus;
import com.smartcredit.enums.EmploymentType;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.exception.DuplicateResourceException;
import com.smartcredit.exception.ValidationException;
import com.smartcredit.repository.ApplicationRepository;
import com.smartcredit.repository.CustomerAccountRepository;
import com.smartcredit.repository.CustomerRepository;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.security.CredentialProtectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final CustomerRepository customerRepository;
    private final CustomerAccountRepository customerAccountRepository;
    private final ApplicationRepository applicationRepository;
    private final CreditRatingService creditRatingService;
    private final CardService cardService;
    private final CredentialProtectionService credentialProtectionService;

    public ApplicationService(
        CustomerRepository customerRepository,
        CustomerAccountRepository customerAccountRepository,
        ApplicationRepository applicationRepository,
        CreditRatingService creditRatingService,
        CardService cardService,
        CredentialProtectionService credentialProtectionService
    ) {
        this.customerRepository = customerRepository;
        this.customerAccountRepository = customerAccountRepository;
        this.applicationRepository = applicationRepository;
        this.creditRatingService = creditRatingService;
        this.cardService = cardService;
        this.credentialProtectionService = credentialProtectionService;
    }

    @Transactional
    public ApplicationResponse submitApplication(ApplicationRequest request) {
        return submitApplication(request, null);
    }

    /**
     * Submits a new credit card application, calculates/reuses credit score,
     * atomically issues a synthetic card when approved, and links to an authenticated account if present.
     */
    @Transactional
    public ApplicationResponse submitApplication(ApplicationRequest request, AccountTokenPrincipal accountPrincipal) {
        validateCrossFieldRules(request);

        String trimmedKey = request.submissionKey().trim();
        if (applicationRepository.existsBySubmissionKey(trimmedKey)) {
            throw new DuplicateResourceException(
                "DUPLICATE_SUBMISSION",
                "This application has already been submitted."
            );
        }

        Customer customer = accountPrincipal != null
            ? resolveCustomerForAccount(request, accountPrincipal)
            : resolveCustomer(request);

        int score = creditRatingService.getOrCalculateScore(customer);
        CardService.CardDecision decision = cardService.decideForScore(score);

        CreditApplication application = new CreditApplication();
        application.setCustomer(customer);
        application.setSubmissionKey(trimmedKey);
        application.setStatus(decision.approved() ? ApplicationStatus.APPROVED : ApplicationStatus.DOCUMENTS_REQUIRED);
        application.setDecisionAt(Instant.now());
        CreditApplication savedApp = applicationRepository.save(application);

        log.info("Processed applicationId={} status={} score={}", savedApp.getId(), savedApp.getStatus(), score);

        if (!decision.approved()) {
            return ApplicationResponse.documentsRequired(savedApp.getId(), score);
        }

        CardService.IssuedCardResult issued = cardService.issueCard(customer, savedApp, decision);
        return new ApplicationResponse(
            savedApp.getId(),
            ApplicationStatus.APPROVED,
            score,
            customer.getFullName(),
            decision.cardType(),
            decision.creditLimit(),
            issued.maskedCardNumber(),
            issued.demoCardNumber(),
            issued.temporaryPin()
        );
    }

    @Transactional(readOnly = true)
    public List<ApplicationSummaryResponse> getApplicationsForAccount(AccountTokenPrincipal principal) {
        CustomerAccount account = customerAccountRepository.findById(principal.accountId())
            .orElseThrow(() -> new AuthenticationFailedException("Account session is invalid."));

        if (account.getCustomer() == null) {
            return List.of();
        }

        return applicationRepository.findByCustomerIdOrderByCreatedAtDesc(account.getCustomer().getId())
            .stream()
            .map(app -> new ApplicationSummaryResponse(
                app.getId(),
                app.getStatus(),
                app.getCreatedAt(),
                app.getDecisionAt()
            ))
            .toList();
    }

    private void validateCrossFieldRules(ApplicationRequest request) {
        boolean requiresEmployer = request.employmentType() == EmploymentType.EMPLOYED
            || request.employmentType() == EmploymentType.SELF_EMPLOYED;
        if (requiresEmployer && (request.employerName() == null || request.employerName().isBlank())) {
            throw new ValidationException(
                "Please correct the highlighted fields.",
                Map.of("employerName", "Employer name is required for the selected employment type")
            );
        }
    }

    private Customer resolveCustomerForAccount(ApplicationRequest request, AccountTokenPrincipal principal) {
        CustomerAccount account = customerAccountRepository.findById(principal.accountId())
            .orElseThrow(() -> new AuthenticationFailedException("Account session is invalid."));

        String normalizedDoc = credentialProtectionService.normalizeDocumentNumber(request.documentNumber());
        String docFingerprint = credentialProtectionService.computeFingerprint(normalizedDoc);

        if (account.getCustomer() != null) {
            Customer linked = account.getCustomer();
            if (!linked.getDocumentType().equals(request.documentType())
                || !linked.getDocumentFingerprint().equals(docFingerprint)) {
                throw new DuplicateResourceException(
                    "IDENTITY_CONFLICT",
                    "Submitted identity details do not match your linked customer profile."
                );
            }
            return linked;
        }

        Customer customer = resolveCustomer(request);
        // Prevent claiming a Customer record already linked to a different account.
        if (customerAccountRepository.existsByCustomerId(customer.getId())) {
            throw new DuplicateResourceException(
                "IDENTITY_CONFLICT",
                "An application with these identity details could not be processed."
            );
        }
        account.setCustomer(customer);
        customerAccountRepository.save(account);
        return customer;
    }

    private Customer resolveCustomer(ApplicationRequest request) {
        String normalizedDoc = credentialProtectionService.normalizeDocumentNumber(request.documentNumber());
        String docFingerprint = credentialProtectionService.computeFingerprint(normalizedDoc);

        return customerRepository.findByDocumentTypeAndDocumentFingerprint(request.documentType(), docFingerprint)
            .map(existing -> {
                // Prevent silent overwrite or mismatching identity reuse.
                if (!existing.getEmail().equalsIgnoreCase(request.email().trim())) {
                    throw new DuplicateResourceException(
                        "IDENTITY_CONFLICT",
                        "An application with these identity details could not be processed."
                    );
                }
                return existing;
            })
            .orElseGet(() -> {
                Customer customer = new Customer();
                customer.setFullName(request.fullName().trim());
                customer.setEmail(request.email().trim());
                customer.setPhone(request.phone().trim());
                customer.setEmploymentType(request.employmentType());
                customer.setEmployerName(request.employerName() != null ? request.employerName().trim() : null);
                customer.setAnnualSalary(request.annualSalary());
                customer.setExistingCardCount(request.existingCardCount());
                customer.setDocumentType(request.documentType());
                customer.setDocumentFingerprint(docFingerprint);
                return customerRepository.save(customer);
            });
    }
}
