package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.UserRequest;
import com.example.taskmanagement.dto.UserResponse;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.entity.User;
import com.example.taskmanagement.exception.DuplicateResourceException;
import com.example.taskmanagement.exception.ResourceNotFoundException;
import com.example.taskmanagement.exception.BusinessRuleException;
import com.example.taskmanagement.repository.UserRepository;
import com.example.taskmanagement.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service // Spring automatically detects this class and creates an object (bean) that can be injected into other classes.
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public UserService(UserRepository userRepository , TaskRepository taskRepository) {
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    public UserResponse createUser(UserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email already in use: " + request.getEmail());
        }
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().trim());
        return mapToResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return mapToResponse(findUserEntity(id));
    }

    public UserResponse updateUser(Long id, UserRequest request) {
        User existing = findUserEntity(id);
        String trimmedEmail = request.getEmail().trim();

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(trimmedEmail, id)) {
            throw new DuplicateResourceException("Email already in use: " + trimmedEmail);
        }

        existing.setName(request.getName().trim());
        existing.setEmail(trimmedEmail);
        return mapToResponse(userRepository.save(existing));
    }

    public void deleteUser(Long id) {
        User existing = findUserEntity(id);
        if (taskRepository.existsByUserIdAndStatus(id, TaskStatus.IN_PROGRESS)) {
            throw new BusinessRuleException(
                    "Cannot delete user ID " + id + " because they have IN_PROGRESS tasks");
        }
        userRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public User findUserEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    private UserResponse mapToResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }
}