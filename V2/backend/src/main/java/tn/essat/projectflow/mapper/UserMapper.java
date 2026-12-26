package tn.essat.projectflow.mapper;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.dto.user.UserResponse;
import tn.essat.projectflow.dto.user.UserSummary;
import tn.essat.projectflow.entity.User;

/** Conversion des utilisateurs en DTO. */
@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getFullName(),
                user.getEmail(), user.getRole(), user.getJobTitle(), user.isActive(), user.getCreatedAt());
    }

    public UserSummary toSummary(User user) {
        if (user == null) {
            return null;
        }
        return new UserSummary(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getJobTitle());
    }
}
