package com.server.mentorgrowth.services.interfaces;

import com.server.mentorgrowth.dtos.response.UserResponse;
import com.server.mentorgrowth.entities.User;
import org.springframework.data.repository.query.Param;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface UserService {

    UserResponse findById(String id);
    User getUserById(String id);
    User findByEmail(String email);
    List<User> findUsersByIds(List<String> userIds);
    List<UserResponse> findAllUsers();
    Map<String, UserResponse> findAndMapUsersByIds(List<String> ids, String userId, String mentorId);
    List<UserResponse> getAllMentors();
    List<UserResponse> getAllMentees();
    UserResponse updateProfilePicture(String id, MultipartFile file);
}
