package banking.loan.customer.handler;

import banking.loan.customer.config.SecurityConfig;
import banking.loan.customer.controller.CustomerController;
import banking.loan.customer.mapper.CustomerMapperImpl;
import banking.loan.customer.model.Customer;
import banking.loan.customer.repository.CustomerRepository;
import banking.loan.customer.repository.CustomerWriter;
import banking.loan.customer.service.impl.CustomerServiceImpl;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import({SecurityConfig.class, CustomerServiceImpl.class, CustomerMapperImpl.class, CustomerWriter.class})
class GlobalExceptionHandlerTest {

    private static final SimpleGrantedAuthority CREATE_CUSTOMER = new SimpleGrantedAuthority("SCOPE_customers.create");

    private static final String VALID_CUSTOMER_JSON = """
            {
              "firstName": "Nuran",
              "lastName": "Mamedli",
              "email": "customer@example.com",
              "phone": "+994501234567"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerRepository customerRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsConflictForDuplicateCustomerEmail() throws Exception {
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenThrow(integrityViolation("23505", "uq_customers_email"));

        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CUSTOMER_JSON))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/v1/customers"))
                .andExpect(jsonPath("$.errors.email").value("A customer with this email already exists."));
    }

    @Test
    void returnsConflictWhenUpdatingToAnEmailAlreadyInUse() throws Exception {
        UUID id = UUID.randomUUID();
        Customer customer = Customer.builder().id(id).email("old@example.test").build();
        when(customerRepository.findById(id)).thenReturn(Optional.of(customer));
        when(customerRepository.saveAndFlush(customer))
                .thenThrow(integrityViolation("23505", "uq_customers_email"));

        mockMvc.perform(put("/api/v1/customers/{id}", id)
                        .with(jwt().jwt(token -> token.claim("scope", "customers.update")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CUSTOMER_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.email").value("A customer with this email already exists."));
    }

    @ParameterizedTest
    @CsvSource({"23505, pk_customers", "23514, uq_customers_email"})
    void keepsOtherIntegrityViolationsAsInternalServerError(String sqlState, String constraint)
            throws Exception {
        when(customerRepository.saveAndFlush(any(Customer.class))).thenThrow(integrityViolation(sqlState, constraint));

        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CUSTOMER_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void returnsGenericErrorWhenServiceThrowsUnexpectedException() throws Exception {
        String internalMessage = "Internal persistence diagnostics";
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenThrow(new IllegalStateException(internalMessage));

        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CUSTOMER_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.path").value("/api/v1/customers"))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(content().string(not(containsString(internalMessage))));
    }

    @Test
    void returnsBadRequestWithMessagesByField() throws Exception {
        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "not-an-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request validation failed."))
                .andExpect(jsonPath("$.path").value("/api/v1/customers"))
                .andExpect(jsonPath("$.errors.firstName").value("First name is required"))
                .andExpect(jsonPath("$.errors.lastName").value("Last name is required"))
                .andExpect(jsonPath("$.errors.email").value("Invalid email"))
                .andExpect(jsonPath("$.errors.phone").value("Phone number is required"));
    }

    @Test
    void acceptsCustomerFieldsAtTheirMaximumLengths() throws Exception {
        when(customerRepository.saveAndFlush(any(Customer.class))).thenAnswer(call -> call.getArgument(0));

        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerAtLengthLimits(0)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("A".repeat(100)));
    }

    @Test
    void rejectsOversizedFieldsBeforeSavingCustomer() throws Exception {
        mockMvc.perform(post("/api/v1/customers")
                        .with(jwt().authorities(CREATE_CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerAtLengthLimits(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("Must be at most 100 characters long"))
                .andExpect(jsonPath("$.errors.lastName").value("Must be at most 100 characters long"))
                .andExpect(jsonPath("$.errors.email").value("Must be at most 150 characters long"))
                .andExpect(jsonPath("$.errors.phone").value("Must be at most 20 characters long"));
        verifyNoInteractions(customerRepository);
    }

    private static String customerAtLengthLimits(int extraCharacters) {
        String domain = "@example." + "a".repeat(60) + "." + "b".repeat(60) + ".com";
        String email = "e".repeat(150 - domain.length() + extraCharacters) + domain;
        return """
                {"firstName":"%s","lastName":"%s","email":"%s","phone":"%s"}
                """.formatted("A".repeat(100 + extraCharacters), "B".repeat(100 + extraCharacters),
                        email, "1".repeat(20 + extraCharacters));
    }

    private static DataIntegrityViolationException integrityViolation(String sqlState, String constraint) {
        SQLException sqlException = new SQLException("Database constraint failed", sqlState);
        ConstraintViolationException hibernateException =
                new ConstraintViolationException("Could not save customer", sqlException, constraint);
        return new DataIntegrityViolationException("Could not save customer", hibernateException);
    }
}
