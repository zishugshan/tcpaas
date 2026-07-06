package com.imscpaas.number.mapper;

import com.imscpaas.number.dto.*;
import com.imscpaas.number.model.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", imports = {Collectors.class, Set.class})
public interface NumberMapper {

    @Mapping(target = "capabilities", source = "capabilities", qualifiedByName = "enumToStringSet")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    PhoneNumberResponse toPhoneNumberResponse(PhoneNumber phoneNumber);

    @Mapping(target = "status", source = "status", qualifiedByName = "orderStatusToString")
    OrderResponse toOrderResponse(NumberOrder order);

    @Mapping(target = "portStatus", source = "portStatus", qualifiedByName = "portStatusToString")
    PortResponse toPortResponse(NumberPort port);

    @Named("enumToStringSet")
    default Set<String> enumToStringSet(Set<NumberCapability> capabilities) {
        if (capabilities == null) return Set.of();
        return capabilities.stream().map(Enum::name).collect(Collectors.toSet());
    }

    @Named("statusToString")
    default String statusToString(NumberStatus status) {
        return status != null ? status.name() : null;
    }

    @Named("orderStatusToString")
    default String orderStatusToString(OrderStatus status) {
        return status != null ? status.name() : null;
    }

    @Named("portStatusToString")
    default String portStatusToString(PortStatus status) {
        return status != null ? status.name() : null;
    }
}
