package banking.loan.customer.service.impl;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.dto.response.pagination.PageResponse;
import banking.loan.customer.exception.CustomerNotFoundException;
import banking.loan.customer.exception.PageOffsetTooLargeException;
import banking.loan.customer.mapper.CustomerMapper;
import banking.loan.customer.model.Customer;
import banking.loan.customer.repository.CustomerRepository;
import banking.loan.customer.repository.CustomerWriter;
import banking.loan.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {
    private final CustomerWriter customerWriter;
    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    public CustomerResponse addCustomer(CustomerRequest request) {
        Customer customer = customerMapper.toEntity(request);
        Customer savedCustomer = customerWriter.save(customer);
        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(UUID id) {
        return customerMapper.toResponse(requireCustomer(id));
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(UUID id, CustomerRequest request) {
        Customer customer = requireCustomer(id);
        customerMapper.updateEntity(request, customer);
        Customer savedCustomer = customerWriter.save(customer);
        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> getAllCustomers(int page, int size) {
        Pageable pagination = PageRequest.of(
                page,
                size,
                Sort.by("createdAt", "id").descending()
        );

        if (pagination.getOffset() > Integer.MAX_VALUE) {
            throw new PageOffsetTooLargeException();
        }

        Page<Customer> customers = customerRepository.findAll(pagination);
        return PageResponse.from(customers.map(customerMapper::toResponse));
    }

    private Customer requireCustomer(UUID id) {
        return customerRepository.findById(id).orElseThrow(CustomerNotFoundException::new);
    }
}
