package banking.loan.customer;

import banking.loan.customer.model.Customer;
import banking.loan.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerApplicationTest {

    private static final String PROFILE_PATH = "/api/v1/customers/{id}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void returnsStoredCustomerProfileWithoutCaching() throws Exception {
        Customer customer = customerRepository.saveAndFlush(Customer.builder()
                .firstName("Test")
                .lastName("Customer")
                .email("profile@example.test")
                .phone("+994501234567")
                .build());

        mockMvc.perform(profileRequest(customer.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.id").value(customer.getId().toString()))
                .andExpect(jsonPath("$.firstName").value("Test"))
                .andExpect(jsonPath("$.lastName").value("Customer"))
                .andExpect(jsonPath("$.email").value("profile@example.test"))
                .andExpect(jsonPath("$.phone").value("+994501234567"))
                .andExpect(jsonPath("$.createdAt").isString());
    }

    @Test
    void returnsNotFoundForMissingCustomer() throws Exception {
        mockMvc.perform(profileRequest(UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer not found."));
    }

    @Test
    void returnsBadRequestForMalformedCustomerId() throws Exception {
        mockMvc.perform(profileRequest("not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("Must be a valid UUID."));
    }

    @Test
    void rejectsUnauthenticatedProfileRequests() throws Exception {
        mockMvc.perform(get(PROFILE_PATH, UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createScopeDoesNotGrantReadAccess() throws Exception {
        mockMvc.perform(get(PROFILE_PATH, UUID.randomUUID())
                        .with(jwt().jwt(token -> token.claim("scope", "customers.create"))))
                .andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder profileRequest(Object id) {
        return get(PROFILE_PATH, id).with(jwt().jwt(token -> token.claim("scope", "customers.read")));
    }
}
