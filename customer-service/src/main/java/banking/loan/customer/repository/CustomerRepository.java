package banking.loan.customer.repository;

import banking.loan.customer.mapper.CustomerMapper;
import banking.loan.customer.model.Customer;
import banking.loan.customer.service.CustomerService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

}
