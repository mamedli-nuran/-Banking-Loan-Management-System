package banking.loan.customer.service;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.dto.response.pagination.PageResponse;

import java.util.UUID;

public interface CustomerService {
    CustomerResponse addCustomer(CustomerRequest request);

    CustomerResponse getCustomer(UUID id);

    CustomerResponse updateCustomer(UUID id, CustomerRequest request);

    PageResponse<CustomerResponse> getAllCustomers(int page, int size);
}
