package com.agrisense.user.mapper;

import com.agrisense.user.dto.UserProfile;
import com.agrisense.user.entity.User;
import com.agrisense.user.entity.UserRole;
import com.agrisense.user.enums.RoleName;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "userId", source = "id")
    @Mapping(target = "roles", source = "assignments")
    UserProfile profile(User user);

    default RoleName roleName(UserRole assignment) {
        return assignment.getRole().getName();
    }
}
