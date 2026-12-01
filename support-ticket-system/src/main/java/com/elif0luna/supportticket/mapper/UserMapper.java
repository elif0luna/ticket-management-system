package com.elif0luna.supportticket.mapper;

import com.elif0luna.supportticket.model.User;
import org.springframework.stereotype.Component;

import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserStatusRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.enums.UserStatus;

@Component
public class UserMapper {
    public UserResponse toResponse(User user) {
		UserResponse response = new UserResponse();
		response.setId(user.getId());
		response.setFirstName(user.getFirstName());
		response.setLastName(user.getLastName());
		response.setEmail(user.getEmail());
		response.setRole(user.getRole());
		response.setRequestedRole(user.getRequestedRole());
		response.setStatus(user.getStatus());
		response.setEmailVerified(user.isEmailVerified());
		response.setDepartment(user.getDepartment());
		response.setCreatedAt(user.getCreatedAt());
		response.setUpdatedAt(user.getUpdatedAt());
		return response;
	}
	
	public User toEntity(CreateUserRequest request) {
		User user = new User();
		user.setFirstName(request.getFirstName().trim());
		user.setLastName(request.getLastName().trim());
		user.setEmail(request.getEmail());
		user.setDepartment(request.getDepartment().trim());
		user.setRole(request.getRole());
		user.setRequestedRole(null);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(false);
		return user;
	}
	
	
	public void toEntity(User user, UpdateUserRequest request) {
		user.setFirstName(request.getFirstName().trim());
		user.setLastName(request.getLastName().trim());
		user.setEmail(request.getEmail());
		user.setRole(request.getRole());
		user.setRequestedRole(null);
		user.setDepartment(request.getDepartment().trim());
	}
	
	public void toEntity(User user, UpdateUserStatusRequest request) {
		user.setStatus(request.getStatus());
	}
}
