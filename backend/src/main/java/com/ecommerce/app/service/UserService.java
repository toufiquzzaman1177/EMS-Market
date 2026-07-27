package com.ecommerce.app.service;

import com.ecommerce.app.dto.UpdateUserRequest;
import com.ecommerce.app.dto.UserDto;
import com.ecommerce.app.entity.User;
import com.ecommerce.app.exception.ResourceNotFoundException;
import com.ecommerce.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    public UserDto getUserProfile(Long userId) {
        log.info("Getting profile for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        
        return UserDto.builder()
                .userId(user.getUserId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .mobileNumber(user.getMobileNumber())
                .build();
    }

    @Transactional
    public UserDto updateUserProfile(Long userId, UpdateUserRequest request) {
        log.info("Updating profile for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        
        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            user.setFirstName(request.getFirstName());
            log.info("Updated firstName to: {}", request.getFirstName());
        }
        
        if (request.getLastName() != null && !request.getLastName().isBlank()) {
            user.setLastName(request.getLastName());
            log.info("Updated lastName to: {}", request.getLastName());
        }
        
        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            user.setMobileNumber(request.getMobileNumber());
            log.info("Updated mobileNumber to: {}", request.getMobileNumber());
        }
        
        User updated = userRepository.save(user);
        log.info("Profile updated successfully for userId: {}", userId);
        
        return UserDto.builder()
                .userId(updated.getUserId())
                .email(updated.getEmail())
                .firstName(updated.getFirstName())
                .lastName(updated.getLastName())
                .mobileNumber(updated.getMobileNumber())
                .build();
    }

    @Transactional
    public void deleteUserAccount(Long userId) {
        log.info("Deleting account for userId: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        
        userRepository.delete(user);
        log.info("Account deleted successfully for userId: {}", userId);
    }
}
