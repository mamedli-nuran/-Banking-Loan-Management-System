package banking.loan.customer.exception;

public class CustomerEmailAlreadyExistsException extends RuntimeException {

    public CustomerEmailAlreadyExistsException(Throwable cause) {
        super("A customer with this email already exists.", cause);
    }
}
