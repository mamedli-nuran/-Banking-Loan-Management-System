package banking.loan.customer.exception;

import static banking.loan.customer.util.ApplicationConstants.PAGE_OFFSET_TOO_LARGE;

public class PageOffsetTooLargeException extends RuntimeException {

    public PageOffsetTooLargeException() {
        super(PAGE_OFFSET_TOO_LARGE);
    }
}
