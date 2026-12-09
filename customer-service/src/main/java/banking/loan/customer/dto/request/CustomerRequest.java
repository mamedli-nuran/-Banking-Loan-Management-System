package banking.loan.customer.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static banking.loan.customer.util.ApplicationConstants.*;

public record CustomerRequest(

    @NotBlank(message = FIRST_NAME_REQUIRED)
    @Size(max = 100, message = FIELD_TOO_LONG)
    String firstName,

    @NotBlank(message = LAST_NAME_REQUIRED)
    @Size(max = 100, message = FIELD_TOO_LONG)
    String lastName,

    @NotBlank(message = EMAIL_REQUIRED)
    @Email(message = INVALID_EMAIL)
    @Size(max = 150, message = FIELD_TOO_LONG)
    String email,

    @NotBlank(message = PHONE_REQUIRED)
    @Size(max = 20, message = FIELD_TOO_LONG)
    String phone

) {
}
