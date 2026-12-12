package banking.loan.customer.mapper;

import banking.loan.customer.dto.request.CustomerRequest;
import banking.loan.customer.dto.response.CustomerResponse;
import banking.loan.customer.model.Customer;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Mappings;
import org.springframework.stereotype.Component;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "createdAt", ignore = true)
    })
    Customer toEntity (CustomerRequest customerRequest);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "phone", source = "phone")
    void updateEntity(CustomerRequest request, @MappingTarget Customer customer);

    CustomerResponse toResponse(Customer customer);



}
