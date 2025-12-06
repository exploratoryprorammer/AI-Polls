package onetoone.LiveDiscussion.controller;

import onetoone.LiveDiscussion.dto.*;
import onetoone.LiveDiscussion.model.*;
import onetoone.LiveDiscussion.service.DiscussionService;
import onetoone.Users.model.Users;
import onetoone.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/discussions")
@Tag(name = "Live Discussion API", description = "Create, manage, and participate in real-time discussions. Supports poll-specific discussions (one-to-many) and general discussions (many-to-many). Features WebSocket-based real-time messaging, direct messages, participant management, and discussion moderation. WebSocket endpoint: ws://server:8080/discussion/{discussionId}?token={authToken}")
@CrossOrigin(origins = "*")
public class DiscussionController {

        @Autowired
        private DiscussionService discussionService;

        @Autowired
        private UserRepository userRepository;

        // Helper method to extract user from auth token
        private Users getUserFromToken(String authToken) {
                if (authToken == null || authToken.isEmpty()) {
                        throw new IllegalArgumentException("Invalid token");
                }
                Users user = userRepository.findByauthtoken(authToken);
                if (user == null) {
                        throw new IllegalArgumentException("Invalid token");
                }
                return user;
        }

        @Operation(summary = "Create Poll Discussion", description = "Creates a new discussion tied to a specific poll (one-to-many relationship). The authenticated user becomes the host. Users must join via REST API before connecting to WebSocket. WebSocket endpoint: ws://server:8080/discussion/{discussionId}?token={authToken}")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Discussion created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"title\": \"Let's discuss Poll #25 results\", \"description\": \"Open discussion about the campus food preferences poll\", \"type\": \"POLL_DISCUSSION\", \"pollId\": 25, \"hostUser\": {\"emailId\": \"user@example.com\", \"name\": \"John Doe\"}, \"createdAt\": \"2025-11-04T14:30:00\", \"active\": true, \"participantCount\": 1, \"messageCount\": 0, \"websocketEndpoint\": \"ws://localhost:8080/discussion/1\"}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request, token, or poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Poll not found\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to create discussion\"}")))
        })
        @PostMapping("/poll/{pollId}")
        public ResponseEntity<?> createPollDiscussion(
                        @Parameter(description = "Poll ID to create discussion for", required = true, example = "25") @PathVariable Long pollId,
                        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Discussion details", required = true, content = @Content(schema = @Schema(implementation = CreateDiscussionRequest.class), examples = @ExampleObject(value = "{\"title\": \"Let's discuss Poll #25 results\", \"description\": \"Open discussion about the campus food preferences poll\"}"))) @RequestBody CreateDiscussionRequest request,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        Discussion discussion = discussionService.createPollDiscussion(
                                        pollId, request.getTitle(), request.getDescription(), user.getEmailId());

                        DiscussionResponse response = buildDiscussionResponse(discussion);
                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to create discussion: " + e.getMessage()));
                }
        }

        @Operation(summary = "Create General Discussion", description = "Creates a new general discussion not tied to any poll (many-to-many relationship). Supports optional tags for categorization. The authenticated user becomes the host. WebSocket endpoint: ws://server:8080/discussion/{discussionId}?token={authToken}")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Discussion created successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 2, \"title\": \"Campus Events Planning\", \"description\": \"Let's coordinate upcoming campus events\", \"type\": \"GENERAL_DISCUSSION\", \"pollId\": null, \"hostUser\": {\"emailId\": \"user@example.com\", \"name\": \"John Doe\"}, \"tags\": [\"events\", \"planning\", \"spring2026\"], \"createdAt\": \"2025-11-04T14:30:00\", \"active\": true, \"participantCount\": 1, \"messageCount\": 0, \"websocketEndpoint\": \"ws://localhost:8080/discussion/2\"}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request or token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Title is required\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to create discussion\"}")))
        })
        @PostMapping("/general")
        public ResponseEntity<?> createGeneralDiscussion(
                        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "General discussion details with optional tags", required = true, content = @Content(schema = @Schema(implementation = CreateGeneralDiscussionRequest.class), examples = @ExampleObject(value = "{\"title\": \"Campus Events Planning\", \"description\": \"Let's coordinate upcoming campus events\", \"tags\": [\"events\", \"planning\", \"spring2026\"]}"))) @RequestBody CreateGeneralDiscussionRequest request,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        Discussion discussion = discussionService.createGeneralDiscussion(
                                        request.getTitle(), request.getDescription(),
                                        request.getTags(), user.getEmailId());

                        DiscussionResponse response = buildDiscussionResponse(discussion);
                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to create discussion: " + e.getMessage()));
                }
        }

        @Operation(summary = "List Discussions", description = "Retrieves all discussions with optional filtering by type (POLL_DISCUSSION, GENERAL_DISCUSSION), active status, specific poll ID, or tags. Returns summary information for each discussion.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "List of discussions returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"id\": 1, \"title\": \"Let's discuss Poll #25 results\", \"type\": \"POLL_DISCUSSION\", \"pollId\": 25, \"hostUser\": {\"emailId\": \"user@example.com\", \"name\": \"John Doe\"}, \"createdAt\": \"2025-11-04T14:30:00\", \"active\": true, \"participantCount\": 5, \"messageCount\": 47, \"lastActivity\": \"2025-11-04T15:45:00\"}]"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to retrieve discussions\"}")))
        })
        @GetMapping
        public ResponseEntity<?> getAllDiscussions(
                        @Parameter(description = "Filter by discussion type", example = "POLL_DISCUSSION") @RequestParam(required = false) String type,
                        @Parameter(description = "Filter by active status", example = "true") @RequestParam(required = false) Boolean active,
                        @Parameter(description = "Filter by specific poll ID", example = "25") @RequestParam(required = false) Long pollId,
                        @Parameter(description = "Filter by tags (comma-separated)", example = "events,planning") @RequestParam(required = false) String tags) {
                try {
                        DiscussionType discussionType = type != null ? DiscussionType.valueOf(type) : null;
                        List<Discussion> discussions = discussionService.getAllDiscussions(
                                        discussionType, active, pollId, tags);

                        List<DiscussionSummaryResponse> responses = discussions.stream()
                                        .map(this::buildDiscussionSummaryResponse)
                                        .collect(Collectors.toList());

                        return ResponseEntity.ok(responses);
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to retrieve discussions: " + e.getMessage()));
                }
        }

        @Operation(summary = "Get Discussion Details", description = "Retrieves complete details for a discussion including full participant list with join times and host status, poll information (if applicable), and WebSocket endpoint.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Discussion details returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"title\": \"Let's discuss Poll #25 results\", \"description\": \"Open discussion about the campus food preferences poll\", \"type\": \"POLL_DISCUSSION\", \"pollId\": 25, \"poll\": {\"id\": 25, \"title\": \"What's your favorite campus food?\", \"type\": \"MULTIPLE_CHOICE\", \"active\": true}, \"hostUser\": {\"emailId\": \"user@example.com\", \"name\": \"John Doe\"}, \"participants\": [{\"emailId\": \"user@example.com\", \"name\": \"John Doe\", \"joinedAt\": \"2025-11-04T14:30:00\", \"isHost\": true}], \"createdAt\": \"2025-11-04T14:30:00\", \"active\": true, \"participantCount\": 2, \"messageCount\": 15, \"lastActivity\": \"2025-11-04T15:45:00\", \"websocketEndpoint\": \"ws://server:8080/discussion/1\"}"))),
                        @ApiResponse(responseCode = "404", description = "Discussion not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Discussion not found\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to retrieve discussion details\"}")))
        })
        @GetMapping("/{discussionId}")
        public ResponseEntity<?> getDiscussionDetails(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId) {
                try {
                        Discussion discussion = discussionService.getDiscussionById(discussionId);
                        List<DiscussionParticipant> participants = discussionService.getParticipants(discussionId);

                        DiscussionDetailResponse response = buildDiscussionDetailResponse(
                                        discussion, participants);

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(Map.of("error", "Discussion not found"));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to retrieve discussion: " + e.getMessage()));
                }
        }

        @Operation(summary = "Join Discussion", description = "Joins an existing discussion. User must join via REST API before connecting to WebSocket. Returns WebSocket endpoint for real-time messaging. Broadcasts USER_JOINED message to all participants.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Successfully joined discussion", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Successfully joined discussion\", \"discussionId\": 1, \"websocketEndpoint\": \"ws://server:8080/discussion/1\", \"participantCount\": 6}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request, token, or already joined", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Already joined this discussion\"}"))),
                        @ApiResponse(responseCode = "403", description = "Discussion is closed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Discussion is closed\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to join discussion\"}")))
        })
        @PostMapping("/{discussionId}/join")
        public ResponseEntity<?> joinDiscussion(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        discussionService.joinDiscussion(discussionId, user.getEmailId());

                        long participantCount = discussionService.getParticipantCount(discussionId);

                        Map<String, Object> response = new HashMap<>();
                        response.put("message", "Successfully joined discussion");
                        response.put("discussionId", discussionId);
                        response.put("websocketEndpoint",
                                        "ws://coms-3090-036.class.las.iastate.edu:8080/discussion/" + discussionId);
                        response.put("participantCount", participantCount);

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (IllegalStateException e) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to join discussion: " + e.getMessage()));
                }
        }

        @Operation(summary = "Leave Discussion", description = "Leaves a discussion the user has joined. Broadcasts USER_LEFT message to remaining participants. User's WebSocket connection should be closed after leaving.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Successfully left discussion", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Successfully left discussion\", \"discussionId\": 1}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request, token, or not a participant", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Not a participant in this discussion\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to leave discussion\"}")))
        })
        @PostMapping("/{discussionId}/leave")
        public ResponseEntity<?> leaveDiscussion(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        discussionService.leaveDiscussion(discussionId, user.getEmailId());

                        Map<String, Object> response = new HashMap<>();
                        response.put("message", "Successfully left discussion");
                        response.put("discussionId", discussionId);

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to leave discussion: " + e.getMessage()));
                }
        }

        @Operation(summary = "Get Discussion Messages", description = "Retrieves message history for a discussion with cursor-based pagination. Supports filtering by message ID (before/after). Returns broadcast messages and direct messages involving the authenticated user. Default limit: 50, max: 200.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Messages returned with pagination info", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"discussionId\": 1, \"messages\": [{\"id\": 101, \"user\": {\"emailId\": \"user@example.com\", \"name\": \"John Doe\"}, \"content\": \"I think the pizza option is winning\", \"messageType\": \"BROADCAST\", \"timestamp\": \"2025-11-04T14:35:00\", \"edited\": false}], \"hasMore\": true, \"nextCursor\": 95}"))),
                        @ApiResponse(responseCode = "403", description = "Not a participant in this discussion", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Not a participant in this discussion\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to retrieve messages\"}")))
        })
        @GetMapping("/{discussionId}/messages")
        public ResponseEntity<?> getDiscussionMessages(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId,
                        @Parameter(description = "Number of messages to retrieve (default: 50, max: 200)", example = "50") @RequestParam(required = false) Integer limit,
                        @Parameter(description = "Get messages before this message ID", example = "100") @RequestParam(required = false) Long before,
                        @Parameter(description = "Get messages after this message ID", example = "50") @RequestParam(required = false) Long after,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);

                        // Check if user is a participant
                        if (!discussionService.isParticipant(discussionId, user.getEmailId())) {
                                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                                .body(Map.of("error", "Not a participant in this discussion"));
                        }

                        List<DiscussionMessage> messages = discussionService.getMessages(
                                        discussionId, limit, before, after);

                        int messageLimit = (limit != null && limit <= 200) ? limit : 50;
                        boolean hasMore = messages.size() >= messageLimit;
                        Long nextCursor = (!messages.isEmpty()) ? messages.get(messages.size() - 1).getId() : null;

                        Map<String, Object> response = new HashMap<>();
                        response.put("discussionId", discussionId);
                        response.put("messages", messages.stream()
                                        .map(this::buildMessageResponse)
                                        .collect(Collectors.toList()));
                        response.put("hasMore", hasMore);
                        response.put("nextCursor", nextCursor);

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to retrieve messages: " + e.getMessage()));
                }
        }

        /**
         * 8. Get Discussion Participants
         * GET /discussions/{discussionId}/participants
         */
        @Operation(summary = "Get Participants", description = "Returns list of all participants in a discussion with their join times, host status, online status, and last seen timestamp.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Participants list returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"discussionId\": 1, \"participantCount\": 5, \"participants\": [{\"emailId\": \"user@example.com\", \"name\": \"John Doe\", \"joinedAt\": \"2025-11-04T14:30:00\", \"isHost\": true, \"isOnline\": true, \"lastSeen\": \"2025-11-04T16:20:00\"}]}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to retrieve participants\"}")))
        })
        @GetMapping("/{discussionId}/participants")
        public ResponseEntity<?> getParticipants(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId) {
                try {
                        List<DiscussionParticipant> participants = discussionService.getParticipants(discussionId);

                        Map<String, Object> response = new HashMap<>();
                        response.put("discussionId", discussionId);
                        response.put("participantCount", participants.size());
                        response.put("participants", participants.stream()
                                        .map(this::buildParticipantResponse)
                                        .collect(Collectors.toList()));

                        return ResponseEntity.ok(response);
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to retrieve participants: " + e.getMessage()));
                }
        }

        /**
         * 9. Close Discussion
         * PUT /discussions/{discussionId}/close
         */
        @Operation(summary = "Close Discussion", description = "Closes an active discussion, preventing new participants from joining. Only the host can close a discussion. Existing participants can still view messages but cannot send new ones.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Discussion successfully closed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Discussion closed successfully\", \"discussionId\": 1, \"closedAt\": \"2025-11-04T16:30:00\"}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request or discussion already closed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Discussion already closed\"}"))),
                        @ApiResponse(responseCode = "403", description = "Only the host can close the discussion", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Only the host can close this discussion\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to close discussion\"}")))
        })
        @PutMapping("/{discussionId}/close")
        public ResponseEntity<?> closeDiscussion(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        discussionService.closeDiscussion(discussionId, user.getEmailId());

                        Discussion discussion = discussionService.getDiscussionById(discussionId);

                        Map<String, Object> response = new HashMap<>();
                        response.put("message", "Discussion closed successfully");
                        response.put("discussionId", discussionId);
                        response.put("closedAt", discussion.getClosedAt());

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(Map.of("error", e.getMessage()));
                } catch (IllegalStateException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to close discussion: " + e.getMessage()));
                }
        }

        /**
         * 10. Delete Discussion
         * DELETE /discussions/{discussionId}
         */
        @Operation(summary = "Delete Discussion", description = "Permanently deletes a discussion and all associated messages and participant records. Only the host can delete a discussion.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Discussion successfully deleted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Discussion deleted successfully\", \"discussionId\": 1}"))),
                        @ApiResponse(responseCode = "403", description = "Only the host can delete the discussion", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Only the host can delete this discussion\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to delete discussion\"}")))
        })
        @DeleteMapping("/{discussionId}")
        public ResponseEntity<?> deleteDiscussion(
                        @Parameter(description = "Discussion ID", required = true, example = "1") @PathVariable Long discussionId,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        discussionService.deleteDiscussion(discussionId, user.getEmailId());

                        Map<String, Object> response = new HashMap<>();
                        response.put("message", "Discussion deleted successfully");
                        response.put("discussionId", discussionId);

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to delete discussion: " + e.getMessage()));
                }
        }

        /**
         * 11. Get User's Discussions
         * GET /discussions/my
         */
        @Operation(summary = "Get User's Discussions", description = "Retrieves discussions related to the authenticated user. Can filter by role (HOST, PARTICIPANT, or ALL) and active status. Returns separate lists for hosted and participating discussions.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "User's discussions returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"hosted\": [{\"id\": 1, \"title\": \"Let's discuss Poll #25 results\", \"type\": \"POLL_DISCUSSION\", \"createdAt\": \"2025-11-04T14:30:00\", \"active\": true, \"participantCount\": 5, \"messageCount\": 47}], \"participating\": [{\"id\": 2, \"title\": \"Campus Events Planning\", \"type\": \"GENERAL_DISCUSSION\", \"joinedAt\": \"2025-11-04T15:00:00\", \"active\": true, \"participantCount\": 12, \"messageCount\": 156}]}"))),
                        @ApiResponse(responseCode = "400", description = "Invalid request or token", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Invalid token\"}"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to retrieve discussions\"}")))
        })
        @GetMapping("/my")
        public ResponseEntity<?> getUserDiscussions(
                        @Parameter(description = "Filter by role (HOST, PARTICIPANT, or ALL)", example = "ALL") @RequestParam(required = false, defaultValue = "ALL") String role,
                        @Parameter(description = "Filter by active status", example = "true") @RequestParam(required = false) Boolean active,
                        @Parameter(description = "Authentication token", required = true) @RequestHeader("Authorization") String authToken) {
                try {
                        Users user = getUserFromToken(authToken);
                        Map<String, List<Discussion>> userDiscussions = discussionService.getUserDiscussions(
                                        user.getEmailId(),
                                        role, active);

                        Map<String, Object> response = new HashMap<>();

                        if (userDiscussions.containsKey("hosted")) {
                                response.put("hosted", userDiscussions.get("hosted").stream()
                                                .map(this::buildDiscussionSummaryResponse)
                                                .collect(Collectors.toList()));
                        }

                        if (userDiscussions.containsKey("participating")) {
                                response.put("participating", userDiscussions.get("participating").stream()
                                                .map(this::buildDiscussionSummaryResponse)
                                                .collect(Collectors.toList()));
                        }

                        return ResponseEntity.ok(response);
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to retrieve discussions: " + e.getMessage()));
                }
        }

        /**
         * 12. Search Discussions
         * GET /discussions/search
         */
        @Operation(summary = "Search Discussions", description = "Searches discussions by query string matching title and description. Can filter by type and tags. Returns discussions with relevance scores.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Search results returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "[{\"id\": 1, \"title\": \"Let's discuss Poll #25 results\", \"description\": \"Open discussion about the campus food preferences poll\", \"type\": \"POLL_DISCUSSION\", \"pollId\": 25, \"relevanceScore\": 0.95, \"participantCount\": 5, \"messageCount\": 47, \"active\": true}]"))),
                        @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to search discussions\"}")))
        })
        @GetMapping("/search")
        public ResponseEntity<?> searchDiscussions(
                        @Parameter(description = "Search query string", required = true, example = "food") @RequestParam String q,
                        @Parameter(description = "Filter by discussion type", example = "POLL_DISCUSSION") @RequestParam(required = false) String type,
                        @Parameter(description = "Filter by tags (comma-separated)", example = "events,planning") @RequestParam(required = false) String tags) {
                try {
                        DiscussionType discussionType = type != null ? DiscussionType.valueOf(type) : null;
                        List<Discussion> results = discussionService.searchDiscussions(q, discussionType, tags);

                        List<DiscussionSummaryResponse> responses = results.stream()
                                        .map(this::buildDiscussionSummaryResponse)
                                        .collect(Collectors.toList());

                        return ResponseEntity.ok(responses);
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Failed to search discussions: " + e.getMessage()));
                }
        }

        // Helper methods to build response objects

        private DiscussionResponse buildDiscussionResponse(Discussion discussion) {
                Map<String, String> hostUser = new HashMap<>();
                hostUser.put("emailId", discussion.getHostUser().getEmailId());
                hostUser.put("name", discussion.getHostUser().getName());

                Long pollId = discussion.getPoll() != null ? discussion.getPoll().getId() : null;

                long participantCount = discussionService.getParticipantCount(discussion.getId());
                long messageCount = discussionService.getMessageCount(discussion.getId());

                return new DiscussionResponse(
                                discussion.getId(),
                                discussion.getTitle(),
                                discussion.getDescription(),
                                discussion.getType().name(),
                                pollId,
                                hostUser,
                                discussion.getCreatedAt(),
                                discussion.isActive(),
                                participantCount,
                                messageCount,
                                "ws://coms-3090-036.class.las.iastate.edu:8080/discussion/" + discussion.getId(),
                                discussion.getTags());
        }

        private DiscussionSummaryResponse buildDiscussionSummaryResponse(Discussion discussion) {
                Map<String, String> hostUser = new HashMap<>();
                hostUser.put("emailId", discussion.getHostUser().getEmailId());
                hostUser.put("name", discussion.getHostUser().getName());

                Long pollId = discussion.getPoll() != null ? discussion.getPoll().getId() : null;

                long participantCount = discussionService.getParticipantCount(discussion.getId());
                long messageCount = discussionService.getMessageCount(discussion.getId());

                return new DiscussionSummaryResponse(
                                discussion.getId(),
                                discussion.getTitle(),
                                discussion.getType().name(),
                                pollId,
                                hostUser,
                                discussion.getCreatedAt(),
                                discussion.isActive(),
                                participantCount,
                                messageCount,
                                discussion.getLastActivity(),
                                discussion.getTags());
        }

        private DiscussionDetailResponse buildDiscussionDetailResponse(
                        Discussion discussion, List<DiscussionParticipant> participants) {
                Map<String, String> hostUser = new HashMap<>();
                hostUser.put("emailId", discussion.getHostUser().getEmailId());
                hostUser.put("name", discussion.getHostUser().getName());

                Long pollId = discussion.getPoll() != null ? discussion.getPoll().getId() : null;

                List<ParticipantResponse> participantResponses = participants.stream()
                                .map(this::buildParticipantResponse)
                                .collect(Collectors.toList());

                long messageCount = discussionService.getMessageCount(discussion.getId());

                return new DiscussionDetailResponse(
                                discussion.getId(),
                                discussion.getTitle(),
                                discussion.getDescription(),
                                discussion.getType().name(),
                                pollId,
                                discussion.getPoll(),
                                hostUser,
                                participantResponses,
                                discussion.getCreatedAt(),
                                discussion.isActive(),
                                participants.size(),
                                messageCount,
                                discussion.getLastActivity(),
                                "ws://coms-3090-036.class.las.iastate.edu:8080/discussion/" + discussion.getId());
        }

        private ParticipantResponse buildParticipantResponse(DiscussionParticipant participant) {
                return new ParticipantResponse(
                                participant.getUser().getEmailId(),
                                participant.getUser().getName(),
                                participant.getJoinedAt(),
                                participant.isHost(),
                                participant.isOnline(),
                                participant.getLastSeen());
        }

        private MessageResponse buildMessageResponse(DiscussionMessage message) {
                Map<String, String> user = new HashMap<>();
                user.put("emailId", message.getSender().getEmailId());
                user.put("name", message.getSender().getName());

                return new MessageResponse(
                                message.getId(),
                                user,
                                message.getContent(),
                                message.getMessageType().name(),
                                message.getRecipientEmail(),
                                message.getTimestamp(),
                                message.isEdited());
        }
}