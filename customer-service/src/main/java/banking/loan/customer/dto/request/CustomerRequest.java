package banking.loan.customer.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import static banking.loan.customer.util.ApplicationConstants.*;

public record CustomerRequest(

    @NotBlank(message = FIRST_NAME_REQUIRED)
    String firstName,

    @NotBlank(message = LAST_NAME_REQUIRED)
    String lastName,

    @NotBlank(message = EMAIL_REQUIRED)
    @Email(message = INVALID_EMAIL)
    String email,

    @NotBlank(message = PHONE_REQUIRED)
    String phone

) {
}