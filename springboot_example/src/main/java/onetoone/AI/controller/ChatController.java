package onetoone.AI.controller;

import onetoone.AI.Service.ChatService;
import onetoone.AI.model.ChatMessage;
import onetoone.Users.model.Users;
import onetoone.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "AI / Chat", description = "Chat endpoints backed by AI services")
public class ChatController {

        @Autowired
        private ChatService chatService;

        @Autowired
        private UserRepository userRepository;

        private static final Logger log = LoggerFactory.getLogger(ChatService.class);

        // Original endpoint (no auth required) - backward compatible
        @Operation(summary = "Chat (public)", description = "Get a chat response without authentication")
        @ApiResponses({ @ApiResponse(responseCode = "200", description = "Chat response returned") })
        @GetMapping("/chat")
        public String chat(@RequestParam String message) {
                return chatService.getChatResponse(message);
        }

        // New authenticated endpoint
        @Operation(summary = "Chat (authenticated)", description = "Get a chat response with authentication")
        @ApiResponses({ @ApiResponse(responseCode = "200", description = "Chat response returned"),
                        @ApiResponse(responseCode = "401", description = "Invalid token") })
        @GetMapping("/chat/auth")
        public String chatWithAuth(
                        @RequestParam String message,
                        @RequestHeader("Authorization") String authToken) {
                return chatService.getChatResponseWithAuth(message, authToken);
        }

        // Get user's chat history
        @Operation(summary = "Get chat history", description = "Return the authenticated user's chat history")
        @ApiResponses({ @ApiResponse(responseCode = "200", description = "History returned"),
                        @ApiResponse(responseCode = "401", description = "Invalid token") })
        @GetMapping("/chat/history")
        public ResponseEntity<?> getChatHistory(@RequestHeader("Authorization") String authToken) {
                // Extract token and get user
                String token = authToken.startsWith("Bearer ")
                                ? authToken.substring(7)
                                : authToken;

                Users user = userRepository.findByauthtoken(token);
                if (user == null) {
                        return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
                }

                List<ChatMessage> history = chatService.getUserChatHistory(user.getEmailId());
                return ResponseEntity.ok(history);
        }

        @Operation(summary = "Get Chat Statistics", description = "Retrieves chat statistics for the authenticated user, including total number of messages sent.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Successfully retrieved chat statistics", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"totalMessages\": 47}"))),
                        @ApiResponse(responseCode = "401", description = "Invalid authentication token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Invalid token\"}")))
        })
        @GetMapping("/chat/stats")
        public ResponseEntity<?> getChatStats(
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                String token = authToken.startsWith("Bearer ")
                                ? authToken.substring(7)
                                : authToken;

                Users user = userRepository.findByauthtoken(token);
                if (user == null) {
                        return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
                }

                long messageCount = chatService.getUserMessageCount(user.getEmailId());
                return ResponseEntity.ok(Map.of("totalMessages", messageCount));
        }
}