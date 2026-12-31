package com.smartcredit.integration;

import com.smartcredit.repository.AuditLogRepository;
import com.smartcredit.repository.CreditCardRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CreditCardWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditCardRepository creditCardRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void fullApprovedApplicationLoginPinChangeAndReplayRejection() throws Exception {
        String submissionKey = UUID.randomUUID().toString();
        String applyPayload = """
            {
              "fullName": "Alex Mercer",
              "email": "alex.mercer@example.test",
              "phone": "5551234567",
              "employmentType": "EMPLOYED",
              "employerName": "Acme Corp",
              "annualSalary": 250000.00,
              "existingCardCount": 0,
              "documentType": "DEMO_ID",
              "documentNumber": "DEMO-1001",
              "submissionKey": "%s"
            }
            """.formatted(submissionKey);

        MvcResult applyResult = mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(applyPayload))
            .andExpect(status().isCreated())
            .andExpect(header().string("Cache-Control", containsString("no-store")))
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.creditScore").value(500))
            .andExpect(jsonPath("$.cardType").value("PLATINUM"))
            .andExpect(jsonPath("$.creditLimit").value(40000.0))
            .andExpect(jsonPath("$.demoCardNumber").isNotEmpty())
            .andExpect(jsonPath("$.temporaryPin").isNotEmpty())
            .andReturn();

        String applyJson = applyResult.getResponse().getContentAsString();
        String demoCardNumber = extractJsonString(applyJson, "demoCardNumber");
        String temporaryPin = extractJsonString(applyJson, "temporaryPin");

        // Duplicate submission key must return 409 without issuing another card
        mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(applyPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("DUPLICATE_SUBMISSION"));

        // Wrong PIN must return generic 401
        String badLoginPayload = """
            {
              "cardNumber": "%s",
              "temporaryPin": "%s",
              "documentNumber": "DEMO-1001"
            }
            """.formatted(demoCardNumber, temporaryPin.equals("0000") ? "9999" : "0000");

        mockMvc.perform(post("/api/auth/first-time-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(badLoginPayload))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTHENTICATION_FAILED"));

        // Valid first-time login issues PIN_SETUP token
        String loginPayload = """
            {
              "cardNumber": "%s",
              "temporaryPin": "%s",
              "documentNumber": "DEMO-1001"
            }
            """.formatted(demoCardNumber, temporaryPin);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/first-time-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("PIN_SETUP"))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        String accessToken = extractJsonString(loginResult.getResponse().getContentAsString(), "accessToken");

        // Unauthenticated change-pin must fail with 401
        String newPin = temporaryPin.equals("4321") ? "8765" : "4321";
        String changePinPayload = """
            {
              "newPin": "%s",
              "confirmPin": "%s"
            }
            """.formatted(newPin, newPin);

        mockMvc.perform(post("/api/cards/change-pin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(changePinPayload))
            .andExpect(status().isUnauthorized());

        // Authorized change-pin succeeds with 204 and writes audit entry
        long auditCountBefore = auditLogRepository.count();
        mockMvc.perform(post("/api/cards/change-pin")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(changePinPayload))
            .andExpect(status().isNoContent());

        assertEquals(auditCountBefore + 1, auditLogRepository.count());

        // Replaying the same setup token must fail with 401
        mockMvc.perform(post("/api/cards/change-pin")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"newPin":"1122","confirmPin":"1122"}
                    """))
            .andExpect(status().isUnauthorized());

        // Reusing old temporary PIN for first-time login must also fail
        mockMvc.perform(post("/api/auth/first-time-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginPayload))
            .andExpect(status().isUnauthorized());

        // Regular customer login with activated card and new PIN succeeds with CUSTOMER_AUTH scope
        String customerLoginPayload = """
            {
              "cardNumber": "%s",
              "pin": "%s"
            }
            """.formatted(demoCardNumber, newPin);

        MvcResult customerLoginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(customerLoginPayload))
            .andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", containsString("no-store")))
            .andExpect(jsonPath("$.scope").value("CUSTOMER_AUTH"))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        String customerToken = extractJsonString(customerLoginResult.getResponse().getContentAsString(), "accessToken");

        // CUSTOMER_AUTH token cannot access PIN_SETUP endpoint
        mockMvc.perform(post("/api/cards/change-pin")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"newPin":"1122","confirmPin":"1122"}
                    """))
            .andExpect(status().isForbidden());

        // Authorized customer profile and cards endpoints return safe data and masked card number
        mockMvc.perform(get("/api/customers/me")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Alex Mercer"))
            .andExpect(jsonPath("$.creditScore").value(500))
            .andExpect(jsonPath("$.cards[0].cardType").value("PLATINUM"))
            .andExpect(jsonPath("$.cards[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.cards[0].maskedCardNumber", startsWith("•••• •••• •••• ")));

        mockMvc.perform(get("/api/cards/me")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].maskedCardNumber", startsWith("•••• •••• •••• ")));

        // Logout invalidates customer session token
        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/customers/me")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isUnauthorized());

        // Same customer submits a second eligible application -> reuses score, issues second independent card
        String secondApplyPayload = """
            {
              "fullName": "Alex Mercer",
              "email": "alex.mercer@example.test",
              "phone": "5551234567",
              "employmentType": "EMPLOYED",
              "employerName": "Acme Corp",
              "annualSalary": 250000.00,
              "existingCardCount": 0,
              "documentType": "DEMO_ID",
              "documentNumber": "DEMO-1001",
              "submissionKey": "%s"
            }
            """.formatted(UUID.randomUUID());

        MvcResult secondApplyResult = mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(secondApplyPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.creditScore").value(500))
            .andExpect(jsonPath("$.cardholderName").value("Alex Mercer"))
            .andExpect(jsonPath("$.cardType").value("PLATINUM"))
            .andExpect(jsonPath("$.demoCardNumber").isNotEmpty())
            .andReturn();

        String secondCardNumber = extractJsonString(secondApplyResult.getResponse().getContentAsString(), "demoCardNumber");
        String secondTempPin = extractJsonString(secondApplyResult.getResponse().getContentAsString(), "temporaryPin");

        // Second card independently completes first-time login and PIN change
        MvcResult secondLogin = mockMvc.perform(post("/api/auth/first-time-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"cardNumber":"%s","temporaryPin":"%s","documentNumber":"DEMO-1001"}
                    """.formatted(secondCardNumber, secondTempPin)))
            .andExpect(status().isOk())
            .andReturn();

        String secondSetupToken = extractJsonString(secondLogin.getResponse().getContentAsString(), "accessToken");
        String secondNewPin = secondTempPin.equals("5678") ? "2468" : "5678";

        mockMvc.perform(post("/api/cards/change-pin")
                .header("Authorization", "Bearer " + secondSetupToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"newPin":"%s","confirmPin":"%s"}
                    """.formatted(secondNewPin, secondNewPin)))
            .andExpect(status().isNoContent());

        // Regular customer login with second card returns BOTH cards in profile
        MvcResult secondCustomerLogin = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"cardNumber":"%s","pin":"%s"}
                    """.formatted(secondCardNumber, secondNewPin)))
            .andExpect(status().isOk())
            .andReturn();

        String secondCustomerToken = extractJsonString(secondCustomerLogin.getResponse().getContentAsString(), "accessToken");

        mockMvc.perform(get("/api/customers/me")
                .header("Authorization", "Bearer " + secondCustomerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cards", hasSize(2)))
            .andExpect(jsonPath("$.cards[0].cardholderName").value("Alex Mercer"))
            .andExpect(jsonPath("$.cards[1].cardholderName").value("Alex Mercer"));
    }

    @Test
    void registeredCustomerAccountCanLoginApplyAndViewApplicationHistory() throws Exception {
        String registerPayload = """
            {
              "fullName": "Elena Rostova",
              "email": "elena.rostova@example.test",
              "password": "Password123!"
            }
            """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.scope").value("ACCOUNT_AUTH"))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        // Duplicate email registration must return 409
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));

        // Account login with email/password returns ACCOUNT_AUTH token
        MvcResult loginResult = mockMvc.perform(post("/api/auth/account-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"elena.rostova@example.test","password":"Password123!"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("ACCOUNT_AUTH"))
            .andReturn();

        String accountToken = extractJsonString(loginResult.getResponse().getContentAsString(), "accessToken");

        // Before applying, /api/applications/me is empty and /api/customers/me returns account details
        mockMvc.perform(get("/api/applications/me")
                .header("Authorization", "Bearer " + accountToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/customers/me")
                .header("Authorization", "Bearer " + accountToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Elena Rostova"))
            .andExpect(jsonPath("$.cards", hasSize(0)));

        // Submit application while authenticated -> linked to Elena's account
        mockMvc.perform(post("/api/applications")
                .header("Authorization", "Bearer " + accountToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Elena Rostova",
                      "email": "elena.rostova@example.test",
                      "phone": "5552223344",
                      "employmentType": "EMPLOYED",
                      "employerName": "Apex Labs",
                      "annualSalary": 180000.00,
                      "existingCardCount": 0,
                      "documentType": "DEMO_ID",
                      "documentNumber": "DEMO-ACC-9001",
                      "submissionKey": "%s"
                    }
                    """.formatted(UUID.randomUUID())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.cardType").value("VISA"));

        // /api/applications/me now shows the application
        mockMvc.perform(get("/api/applications/me")
                .header("Authorization", "Bearer " + accountToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].status").value("APPROVED"));

        // ACCOUNT_AUTH cannot access PIN_SETUP endpoint
        mockMvc.perform(post("/api/cards/change-pin")
                .header("Authorization", "Bearer " + accountToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"newPin":"1234","confirmPin":"1234"}
                    """))
            .andExpect(status().isForbidden());

        // Logout invalidates ACCOUNT_AUTH token
        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + accountToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/applications/me")
                .header("Authorization", "Bearer " + accountToken))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void documentsRequiredCreatesNoCardAndReturnsNullCardFields() throws Exception {
        long cardCountBefore = creditCardRepository.count();
        String payload = """
            {
              "fullName": "Sam Rivera",
              "email": "sam.rivera@example.test",
              "phone": "5559876543",
              "employmentType": "STUDENT",
              "employerName": "",
              "annualSalary": 35000.00,
              "existingCardCount": 0,
              "documentType": "DEMO_ID",
              "documentNumber": "DEMO-2002",
              "submissionKey": "%s"
            }
            """.formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DOCUMENTS_REQUIRED"))
            .andExpect(jsonPath("$.creditScore").value(50))
            .andExpect(jsonPath("$.cardType").value(nullValue()))
            .andExpect(jsonPath("$.demoCardNumber").value(nullValue()))
            .andExpect(jsonPath("$.temporaryPin").value(nullValue()));

        assertEquals(cardCountBefore, creditCardRepository.count());
    }

    @Test
    void validationErrorsReturn400WithFieldErrors() throws Exception {
        String invalidPayload = """
            {
              "fullName": "",
              "email": "not-an-email",
              "phone": "12",
              "employmentType": "EMPLOYED",
              "employerName": "",
              "annualSalary": -10,
              "existingCardCount": -1,
              "documentType": "DEMO_ID",
              "documentNumber": "A",
              "submissionKey": ""
            }
            """;

        mockMvc.perform(post("/api/applications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    private String extractJsonString(String json, String key) {
        String pattern = "\"" + key + "\":\"";
        int start = json.indexOf(pattern) + pattern.length();
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
