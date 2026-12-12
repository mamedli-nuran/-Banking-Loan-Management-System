package banking.loan.customer.util;


import lombok.experimental.UtilityClass;

@UtilityClass
public class ApplicationConstants {
    public static final String FIRST_NAME_REQUIRED = "First name is required";
    public static final String LAST_NAME_REQUIRED = "Last name is required";
    public static final String EMAIL_REQUIRED = "Email is required";
    public static final String PHONE_REQUIRED = "Phone number is required";
    public static final String INVALID_EMAIL = "Invalid email";
    public static final String FIELD_TOO_LONG = "Must be at most {max} characters long";
    public static final String PAGE_TOO_SMALL = "Page must be greater than or equal to {value}.";
    public static final String SIZE_TOO_SMALL = "Page size must be at least {value}.";
    public static final String SIZE_TOO_LARGE = "Page size must not exceed {value}.";
    public static final String INVALID_INTEGER = "Must be a valid integer.";
    public static final String PAGE_OFFSET_TOO_LARGE = "Page number is too large for the requested page size.";
}
