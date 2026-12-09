package banking.loan.customer.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CustomerResponse(
    UUID id,
    String firstName,
    String lastName,
    String email,
    String phone,
    LocalDateTime createdAt

) {
}
