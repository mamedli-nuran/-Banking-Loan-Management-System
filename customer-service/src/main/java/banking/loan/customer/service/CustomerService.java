package banking.loan.customer.service;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.model.Customer;

public interface CustomerService {
    CustomerResponse addCustomer(CustomerRequest request);
}
