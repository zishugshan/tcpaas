package com.imscpaas.auth.mapper;

import com.imscpaas.auth.dto.AuthResponse;
import com.imscpaas.auth.dto.RegisterRequest;
import com.imscpaas.auth.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Mapper(componentModel = "spring", imports = {UUID.class, Instant.class})
public abstract class UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", source = "request.email")
    @Mapping(target = "password", source = "password")
    @Mapping(target = "firstName", source = "request.firstName")
    @Mapping(target = "lastName", source = "request.lastName")
    @Mapping(target = "tenantId", source = "request.tenantId")
    @Mapping(target = "organizationId", source = "request.organizationId")
    @Mapping(target = "enabled", constant = "true")
    @Mapping(target = "emailVerified", constant = "false")
    @Mapping(target = "accountNonExpired", constant = "true")
    @Mapping(target = "accountNonLocked", constant = "true")
    @Mapping(target = "credentialsNonExpired", constant = "true")
    @Mapping(target = "failedLoginAttempts", constant = "0")
    @Mapping(target = "roles", source = "roles", defaultExpression = "java(java.util.Set.of(\"ROLE_USER\"))")
    @Mapping(target = "lockoutTime", ignore = true)
    @Mapping(target = "lastLoginAt", ignore = true)
    @Mapping(target = "lastLoginIp", ignore = true)
    @Mapping(target = "createdAt", expression = "java(Instant.now())")
    @Mapping(target = "updatedAt", expression = "java(Instant.now())")
    public abstract User toEntity(RegisterRequest request, String password, Set<String> roles);

    @Mapping(target = "accessToken", source = "accessToken")
    @Mapping(target = "refreshToken", source = "refreshToken")
    @Mapping(target = "tokenType", constant = "Bearer")
    @Mapping(target = "expiresIn", source = "expiresIn")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "roles", source = "user.roles")
    @Mapping(target = "tenantId", source = "user.tenantId")
    @Mapping(target = "organizationId", source = "user.organizationId")
    @Mapping(target = "loginAt", expression = "java(Instant.now())")
    @Mapping(target = "emailVerified", source = "user.emailVerified")
    @Mapping(target = "scope", ignore = true)
    public abstract AuthResponse toAuthResponse(User user, long expiresIn, String accessToken, String refreshToken);

    @Named("defaultRoles")
    protected Set<String> defaultRoles() {
        return Set.of("ROLE_USER");
    }
}
