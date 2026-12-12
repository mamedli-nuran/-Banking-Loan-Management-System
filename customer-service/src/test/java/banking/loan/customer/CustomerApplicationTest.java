package banking.loan.customer;

import banking.loan.customer.model.Customer;
import banking.loan.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerApplicationTest {

    private static final String CUSTOMERS_PATH = "/api/v1/customers";
    private static final String PROFILE_PATH = CUSTOMERS_PATH + "/{id}";
    private static final String UPDATED_PROFILE_JSON = """
            {
              "firstName": "Updated",
              "lastName": "Profile",
              "email": "updated@example.test",
              "phone": "+994509876543"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @ParameterizedTest
    @CsvSource({
            "page, -1, Page must be greater than or equal to 0.",
            "size, 0, Page size must be at least 1.",
            "size, 21, Page size must not exceed 20.",
            "page, abc, Must be a valid integer.",
            "size, abc, Must be a valid integer.",
            "page, 107374183, Page number is too large for the requested page size."
    })
    void returnsValidationErrorForInvalidPagination(String parameter, String value, String message) throws Exception {
        mockMvc.perform(listRequest().param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request validation failed."))
                .andExpect(jsonPath("$.path").value(CUSTOMERS_PATH))
                .andExpect(jsonPath("$.errors." + parameter).value(message));
    }

    @Test
    void reportsBothPaginationViolations() throws Exception {
        mockMvc.perform(listRequest().param("page", "-1").param("size", "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value("Page must be greater than or equal to 0."))
                .andExpect(jsonPath("$.errors.size").value("Page size must not exceed 20."));
    }

    @Test
    void returnsFirstPageWithDefaultSize() throws Exception {
        mockMvc.perform(listRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(20));
    }

    @Test
    void acceptsMaximumJpaOffsetAndReturnsEmptyPage() throws Exception {
        mockMvc.perform(listRequest().param("page", "2147483647").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.meta.size").value(1))
                .andExpect(jsonPath("$.meta.hasNext").value(false));
    }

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

    @Test
    void updatesExistingProfileAndAcceptsTheSamePutAgain() throws Exception {
        Customer customer = customerRepository.saveAndFlush(Customer.builder()
                .firstName("Original")
                .lastName("Profile")
                .email("original@example.test")
                .phone("+994501234567")
                .build());
        UUID id = customer.getId();
        Customer original = customerRepository.findById(id).orElseThrow();

        mockMvc.perform(updateRequest(id).content(UPDATED_PROFILE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.lastName").value("Profile"))
                .andExpect(jsonPath("$.email").value("updated@example.test"))
                .andExpect(jsonPath("$.phone").value("+994509876543"));

        mockMvc.perform(updateRequest(id).content(UPDATED_PROFILE_JSON))
                .andExpect(status().isOk());

        Customer updated = customerRepository.findById(id).orElseThrow();
        assertThat(updated.getFirstName()).isEqualTo("Updated");
        assertThat(updated.getEmail()).isEqualTo("updated@example.test");
        assertThat(updated.getPhone()).isEqualTo("+994509876543");
        assertThat(updated.getCreatedAt()).isEqualTo(original.getCreatedAt());
    }

    @Test
    void rejectsIncompleteProfileUpdate() throws Exception {
        mockMvc.perform(updateRequest(UUID.randomUUID()).content("""
                        {"firstName": "Updated"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.lastName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingCustomer() throws Exception {
        mockMvc.perform(updateRequest(UUID.randomUUID()).content(UPDATED_PROFILE_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void readAndCreateScopesDoNotGrantUpdateAccess() throws Exception {
        mockMvc.perform(put(PROFILE_PATH, UUID.randomUUID())
                        .with(jwt().jwt(token -> token.claim("scope", "customers.read customers.create")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATED_PROFILE_JSON))
                .andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder listRequest() {
        return get(CUSTOMERS_PATH).with(jwt().jwt(token -> token.claim("scope", "customers.read")));
    }

    private static MockHttpServletRequestBuilder profileRequest(Object id) {
        return get(PROFILE_PATH, id).with(jwt().jwt(token -> token.claim("scope", "customers.read")));
    }

    private static MockHttpServletRequestBuilder updateRequest(UUID id) {
        return put(PROFILE_PATH, id)
                .with(jwt().jwt(token -> token.claim("scope", "customers.update")))
                .contentType(MediaType.APPLICATION_JSON);
    }
}
