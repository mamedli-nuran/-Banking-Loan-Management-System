package banking.loan.customer.service.impl;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.mapper.CustomerMapper;
import banking.loan.customer.model.Customer;
import banking.loan.customer.repository.CustomerWriter;
import banking.loan.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CustomerWriter customerWriter;
    private final CustomerMapper customerMapper;

    @Override
    public CustomerResponse addCustomer(CustomerRequest request) {
        Customer customer = customerMapper.toEntity(request);
        Customer savedCustomer = customerWriter.save(customer);
        return customerMapper.toResponse(savedCustomer);
    }
}
