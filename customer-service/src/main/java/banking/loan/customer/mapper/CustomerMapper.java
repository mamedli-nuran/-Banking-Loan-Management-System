package banking.loan.customer.mapper;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.model.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;
import org.springframework.stereotype.Component;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "createdAt", ignore = true)
    })
    Customer toEntity (CustomerRequest customerRequest);


    CustomerResponse toResponse(Customer customer);
}
