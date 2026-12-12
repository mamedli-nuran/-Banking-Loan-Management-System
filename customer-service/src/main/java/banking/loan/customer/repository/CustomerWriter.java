package banking.loan.customer.repository;

import banking.loan.customer.exception.CustomerEmailAlreadyExistsException;
import banking.loan.customer.model.Customer;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerWriter {
    private static final String UNIQUE_VIOLATION_SQL_STATE = "23505";
    private static final String CUSTOMER_EMAIL_CONSTRAINT = "uq_customers_email";

    private final CustomerRepository customerRepository;

    public Customer save(Customer customer) {
        try {
            return customerRepository.saveAndFlush(customer);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateEmail(exception)) {
                throw new CustomerEmailAlreadyExistsException(exception);
            }
            throw exception;
        }
    }

    private boolean isDuplicateEmail(DataIntegrityViolationException exception) {
        for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && UNIQUE_VIOLATION_SQL_STATE.equals(violation.getSQLState())
                    && CUSTOMER_EMAIL_CONSTRAINT.equals(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
