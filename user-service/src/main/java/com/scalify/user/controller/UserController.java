package com.scalify.user.controller;

import com.scalify.user.domain.UserAccount;
import com.scalify.user.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserProfileResponse getCurrentUser(
            @RequestHeader(name = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            throw new IllegalArgumentException("Missing authenticated user context");
        }
        return UserProfileResponse.from(userService.getUser(userId));
    }

    @GetMapping("/{id}")
    public UserProfileResponse getUser(@PathVariable("id") Long id) {
        return UserProfileResponse.from(userService.getUser(id));
    }

    @ExceptionHandler({IllegalArgumentException.class, EntityNotFoundException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public AuthController.ErrorResponse handleBadRequest(RuntimeException exception) {
        return new AuthController.ErrorResponse(exception.getMessage());
    }

    public record UserProfileResponse(Long id, String email, String fullName, String role) {
        static UserProfileResponse from(UserAccount account) {
            return new UserProfileResponse(account.getId(), account.getEmail(), account.getFullName(), account.getRole());
        }
    }
}
