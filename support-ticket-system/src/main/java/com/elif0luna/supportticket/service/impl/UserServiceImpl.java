package com.elif0luna.supportticket.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;

import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserStatusRequest;
import com.elif0luna.supportticket.service.UserService;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.mapper.UserMapper;
import com.elif0luna.supportticket.exception.UserNotFoundException;
import com.elif0luna.supportticket.exception.UserAlreadyExistsException;

@Service
public class UserServiceImpl implements UserService{
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    public UserServiceImpl(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
    }
    
    @Override
    public UserResponse createUser(CreateUserRequest request) {
        if(userRepository.existsByEmail(request.getEmail())) {
			throw new UserAlreadyExistsException("User is already exist with this email "+request.getEmail());
		}
		User user = userMapper.toEntity(request);
		User savedUser = userRepository.save(user);
		return userMapper.toResponse(savedUser);
    }
    
    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
			.stream()
			.map(user -> userMapper.toResponse(user))
			.toList();
    }
    @Override
    public UserResponse getUserById(Long id) {
        User user = findUserOrThrow(id);
		return userMapper.toResponse(user);
    }

    @Override
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findUserOrThrow(id);
		userMapper.toEntity(user, request);
		User updatedUser = userRepository.save(user);
		return userMapper.toResponse(updatedUser);
    }
    @Override 
    public UserResponse updateUserStatus(Long id, @Valid UpdateUserStatusRequest request) {
        User user = findUserOrThrow(id);
		userMapper.toEntity(user, request);
		User updatedUser = userRepository.save(user);
		return userMapper.toResponse(updatedUser);
    }
}