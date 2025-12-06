package onetoone.Users.controller;

import java.util.UUID;

import onetoone.Users.dto.ForgotPasswordRequest;
import onetoone.Users.dto.LoginRequest;
import onetoone.Users.dto.ResetPasswordRequest;
import onetoone.Users.repository.UserRepository;
import onetoone.Users.model.Users;
import onetoone.Users.service.MailingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Users", description = "User registration, login and account management endpoints")
public class UserController {

    @Autowired
    UserRepository userRepository;

    @Autowired
    MailingService emailService;

    private String success = "{\"message\":\"success\"}";
    private String failure = "{\"message\":\"failure\"}";

    @PostMapping(path = "/users")
    @Operation(summary = "Create user", description = "Register a new user")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "User created or error message") })
    String createUser(@RequestBody Users user) {
        if (user == null)
            return failure;
        // prevent same user signing up more than once
        if (userRepository.findByEmailId(user.getEmailId()) != null) {
            return "{\"message\":\"This email is already in use\"}";
        }
        String token = UUID.randomUUID().toString();
        user.setVerificationToken(token);
        user.setVerified(false);
        userRepository.save(user);
        String verificationLink = token;
        emailService.sendVerificationEmail(user.getEmailId(), verificationLink);
        return success;
    }

    @PostMapping("/users/logout")
    @Operation(summary = "Logout", description = "Invalidate the user's auth token")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Logout result") })
    public String logout(@RequestHeader("Authorization") String token) {
        Users user = userRepository.findByauthtoken(token);

        if (user != null) {
            user.setAuthtoken(null);
            userRepository.save(user);
            return "{ \"message\":\"Logout successful\" }";
        }
        return "{ \"message\":\"Invalid token\" }";
    }

    @PostMapping("/users/login")
    @Operation(summary = "Login", description = "Authenticate user and return a token")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Login result with token or error") })
    String login(@RequestBody LoginRequest request) {
        Users user = userRepository.findByEmailIdAndPassword(request.getEmail(), request.getPassword());
        if (user != null && user.isVerified()) {
            String token = UUID.randomUUID().toString();
            user.setAuthtoken(token);
            userRepository.save(user);
            return "{ \"message\":\"Login successful\", \"token\":\"" + token + "\" }";
        }
        return "{\"message\":\"Invalid email, password, or not verified\"}";
    }

    @GetMapping("/users/me")
    @Operation(summary = "Current user", description = "Return the currently authenticated user")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "User info or error") })
    public String currentUser(@RequestHeader("Authorization") String token) {
        Users user = userRepository.findByauthtoken(token);

        if (user == null) {
            return "{ \"message\":\"Invalid or expired token\" }";
        }

        return "{ \"user\":\"" + user.getEmailId() + "\" }";
    }

    @GetMapping("/users/verify")
    @Operation(summary = "Verify email", description = "Verify a user's email using a token")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Verification result") })
    String verifyUser(@RequestParam String token) {
        Users user = userRepository.findByVerificationToken(token);
        if (user != null) {
            user.setVerified(true);
            user.setVerificationToken(null);
            userRepository.save(user);
            return "{\"message\":\"Email verified successfully!\"}";
        }
        return "{\"message\":\"Invalid or expired token!\"}";
    }

    @PutMapping("/users/forgot-password")
    @Operation(summary = "Forgot password", description = "Send password reset link to user email")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Reset link sent or error") })
    String forgotPassword(@RequestBody ForgotPasswordRequest request) {
        Users user = userRepository.findByEmailId(request.getEmail());
        if (user == null) {
            return failure;
        }
        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        userRepository.save(user);

        String resetToken = token;
        emailService.sendPasswordResetEmail(user.getEmailId(), resetToken);
        return "{\"message\":\"Password reset link sent to your email\"}";
    }

    @PutMapping("/users/reset-password")
    @Operation(summary = "Reset password", description = "Reset user's password using a reset token")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Password reset result") })
    String resetPassword(@RequestBody ResetPasswordRequest request) {
        Users user = userRepository.findByResetToken(request.getToken());
        if (user == null) {
            return "{\"message\":\"Invalid or expired reset token\"}";
        }
        user.setPassword(request.getNewPassword());
        user.setResetToken(null);
        userRepository.save(user);
        return "{\"message\":\"Password reset successful\"}";
    }

    @DeleteMapping(path = "/users/{email}")
    @Operation(summary = "Delete user", description = "Delete a user by email")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Deletion result") })
    String deleteUser(@PathVariable String email) {
        if (userRepository.existsById(email)) {
            userRepository.deleteById(email);
            return success;
        }
        return failure;
    }

    @GetMapping("/users/{email}")
    @Operation(summary = "Get user by email", description = "Retrieve a user by email")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "User returned or error") })
    public String getUserById(@PathVariable String email) {
        Users user = userRepository.findByEmailId(email);
        if (user == null) {
            return "{\"message\":\"No user with the given email.\"}";
        }
        return "{\"user\":\"" + user.getEmailId() + "\"}";
    }

    @PutMapping("/users/{email}")
    @Operation(summary = "Update user", description = "Update a user's information")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Update result") })
    public String updateUser(@PathVariable String email, @RequestBody Users updatedUser) {
        Users existingUser = userRepository.findByEmailId(email);
        if (existingUser == null) {
            return "{\"message\":\"No user with the given email.\"}";
        }
        if (updatedUser.getEmailId() != null)
            existingUser.setEmailId(updatedUser.getEmailId());
        if (updatedUser.getPassword() != null)
            existingUser.setPassword(updatedUser.getPassword());
        if (updatedUser.getName() != null)
            existingUser.setName(updatedUser.getName());
        userRepository.save(existingUser);
        return "{\"message\":\"User updated!\"}";
    }
}
