package onetoone.PollingWindow.controller;

import onetoone.PollingWindow.dto.PollingWindowDTO;
import onetoone.PollingWindow.model.PollingWindow;
import onetoone.PollingWindow.service.PollingWindowService;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/polling-windows")
@Tag(name = "Polling Window API", description = "Time-based voting control for polls. Create windows with start/end times, target specific groups or users, and manage window statuses (SCHEDULED, ACTIVE, CLOSED, EXPIRED). Supports manual and automatic opening/closing.")
public class PollingWindowController {

    @Autowired
    private PollingWindowService pollingWindowService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Operation(summary = "Create Polling Window", description = "Creates a new time-based polling window for a poll. Can target specific groups and/or individual users. Windows can be scheduled with start/end times or opened manually. Supports automatic opening/closing based on time.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Polling window created successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PollingWindowDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"Morning Voting Session\", \"startTime\": \"2025-11-22T09:00:00\", \"endTime\": \"2025-11-22T12:00:00\", \"active\": false, \"windowStatus\": \"SCHEDULED\", \"creatorEmail\": \"admin@example.com\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request data", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"pollId, windowName, and creatorEmail are required\"}")))
    })
    @PostMapping
    public ResponseEntity<?> createPollingWindow(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Polling window details including poll ID, name, times, and target users/groups", required = true, content = @Content(examples = @ExampleObject(value = "{\"pollId\": 1, \"windowName\": \"Morning Voting Session\", \"creatorEmail\": \"admin@example.com\", \"startTime\": \"2025-11-22T09:00:00\", \"endTime\": \"2025-11-22T12:00:00\", \"groupIds\": [1, 2], \"individualUserEmails\": [\"user1@example.com\", \"user2@example.com\"]}"))) @RequestBody Map<String, Object> request) {
        try {
            Long pollId = Long.valueOf(request.get("pollId").toString());
            String windowName = (String) request.get("windowName");
            String creatorEmail = (String) request.get("creatorEmail");

            if (pollId == null || windowName == null || creatorEmail == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "pollId, windowName, and creatorEmail are required"));
            }

            LocalDateTime startTime = null;
            LocalDateTime endTime = null;

            if (request.containsKey("startTime") && request.get("startTime") != null) {
                startTime = LocalDateTime.parse((String) request.get("startTime"), DATE_FORMATTER);
            }
            if (request.containsKey("endTime") && request.get("endTime") != null) {
                endTime = LocalDateTime.parse((String) request.get("endTime"), DATE_FORMATTER);
            }

            Set<Long> groupIds = null;
            if (request.containsKey("groupIds") && request.get("groupIds") != null) {
                @SuppressWarnings("unchecked")
                List<Integer> groupIdsList = (List<Integer>) request.get("groupIds");
                groupIds = groupIdsList.stream()
                        .map(Long::valueOf)
                        .collect(Collectors.toSet());
            }

            Set<String> individualUserEmails = null;
            if (request.containsKey("individualUserEmails") && request.get("individualUserEmails") != null) {
                @SuppressWarnings("unchecked")
                List<String> emailsList = (List<String>) request.get("individualUserEmails");
                individualUserEmails = new HashSet<>(emailsList);
            }

            PollingWindow window = pollingWindowService.createPollingWindow(
                    pollId, windowName, creatorEmail, startTime, endTime, groupIds, individualUserEmails);

            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Open/activate a polling window
     * Will fail if outside time boundaries
     */
    @Operation(summary = "Open Polling Window", description = "Opens or activates a polling window. Window must be within its scheduled time range to open. Sets active status to true and allows targeted users to vote.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Window successfully opened", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Window opened\", \"windowId\": 1, \"active\": true}"))),
            @ApiResponse(responseCode = "400", description = "Cannot open window (outside time range or already active)", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Window is outside scheduled time range\"}")))
    })
    @PutMapping("/{windowId}/open")
    public ResponseEntity<?> openPollingWindow(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId) {
        try {
            PollingWindow window = pollingWindowService.openPollingWindow(windowId);
            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(Map.of(
                    "message", "Polling window opened",
                    "window", dto,
                    "status", window.getWindowStatus()));
        } catch (IllegalStateException e) {
            // Return 400 with specific error about time boundaries
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage(),
                    "canForceOpen", true,
                    "hint", "Use /force-open endpoint to override time restrictions"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Force Open Window", description = "Force opens a polling window bypassing time restrictions (admin override). Useful for emergency voting sessions or testing. Sets active status to true regardless of scheduled times.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Window force-opened successfully", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Polling window force-opened (time restrictions bypassed)\", \"window\": {\"id\": 1, \"active\": true}, \"status\": \"ACTIVE\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request or window not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Window not found\"}")))
    })
    @PutMapping("/{windowId}/force-open")
    public ResponseEntity<?> forceOpenPollingWindow(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId) {
        try {
            PollingWindow window = pollingWindowService.forceOpenPollingWindow(windowId);
            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(Map.of(
                    "message", "Polling window force-opened (time restrictions bypassed)",
                    "window", dto,
                    "status", window.getWindowStatus()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Close Polling Window", description = "Closes an active polling window, preventing further voting. Sets active status to false and manuallyClosed flag to true. Users in targeted groups/list will no longer be able to vote.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Window successfully closed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Polling window closed\", \"window\": {\"id\": 1, \"active\": false, \"manuallyClosed\": true}, \"status\": \"CLOSED\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request or window not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Window not found\"}")))
    })
    @PutMapping("/{windowId}/close")
    public ResponseEntity<?> closePollingWindow(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId) {
        try {
            PollingWindow window = pollingWindowService.closePollingWindow(windowId);
            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(Map.of(
                    "message", "Polling window closed",
                    "window", dto,
                    "status", window.getWindowStatus()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Can User Vote", description = "Checks if a specific user is eligible to vote on a poll based on active polling windows. Returns eligibility status, reason, and active window details if applicable. User must be in targeted groups or individual user list.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Eligibility check completed", content = @Content(mediaType = "application/json", examples = {
                    @ExampleObject(name = "Eligible", value = "{\"canVote\": true, \"reason\": \"User is in active window\", \"activeWindow\": {\"id\": 1, \"name\": \"Morning Session\"}}"),
                    @ExampleObject(name = "Not Eligible", value = "{\"canVote\": false, \"reason\": \"No active window for this user\", \"activeWindow\": null}")
            }))
    })
    @GetMapping("/poll/{pollId}/can-vote")
    public ResponseEntity<?> canUserVote(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User's email ID", required = true, example = "user@example.com") @RequestParam String userEmail) {
        try {
            boolean canVote = pollingWindowService.canUserVoteOnPoll(pollId, userEmail);

            // Get active window for additional context
            Optional<PollingWindow> activeWindow = pollingWindowService.getCurrentActiveWindow(pollId);

            Map<String, Object> response = new HashMap<>();
            response.put("canVote", canVote);
            response.put("pollId", pollId);
            response.put("userEmail", userEmail);

            if (activeWindow.isPresent()) {
                response.put("windowStatus", activeWindow.get().getWindowStatus());
                response.put("windowId", activeWindow.get().getId());
                response.put("withinTimeWindow", activeWindow.get().isWithinTimeWindow());
            } else {
                response.put("windowStatus", "NO_ACTIVE_WINDOW");
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get the currently active window for a poll
     */
    @Operation(summary = "Get Active Window", description = "Retrieves the currently active polling window for a poll. Returns window details including status, times, and targeted users/groups. Returns null if no window is currently active.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Active window returned (or null if none active)", content = @Content(mediaType = "application/json", examples = {
                    @ExampleObject(name = "Active Window", value = "{\"window\": {\"id\": 1, \"name\": \"Morning Session\", \"active\": true, \"windowStatus\": \"ACTIVE\", \"startTime\": \"2025-11-22T09:00:00\", \"endTime\": \"2025-11-22T12:00:00\"}}"),
                    @ExampleObject(name = "No Active Window", value = "{\"window\": null, \"message\": \"No active window for this poll\"}")
            }))
    })
    @GetMapping("/poll/{pollId}/active")
    public ResponseEntity<?> getCurrentActiveWindow(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId) {
        try {
            Optional<PollingWindow> window = pollingWindowService.getCurrentActiveWindow(pollId);
            if (window.isPresent()) {
                PollingWindowDTO dto = PollingWindowDTO.fromEntity(window.get());
                return ResponseEntity.ok(Map.of(
                        "window", dto,
                        "status", window.get().getWindowStatus(),
                        "withinTimeWindow", window.get().isWithinTimeWindow()));
            } else {
                return ResponseEntity.ok(Map.of(
                        "message", "No active polling window",
                        "status", "NO_ACTIVE_WINDOW"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all windows for a poll with their statuses
     */
    @Operation(summary = "List Windows for Poll", description = "Retrieves all polling windows for a specific poll with their current statuses (SCHEDULED, ACTIVE, CLOSED, EXPIRED). Includes window details, times, and targeted users/groups.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of windows returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"windows\": [{\"id\": 1, \"name\": \"Morning Session\", \"active\": true, \"windowStatus\": \"ACTIVE\", \"startTime\": \"2025-11-22T09:00:00\", \"endTime\": \"2025-11-22T12:00:00\"}, {\"id\": 2, \"name\": \"Afternoon Session\", \"active\": false, \"windowStatus\": \"SCHEDULED\", \"startTime\": \"2025-11-22T13:00:00\", \"endTime\": \"2025-11-22T17:00:00\"}]}")))
    })
    @GetMapping("/poll/{pollId}")
    public ResponseEntity<?> getWindowsForPoll(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId) {
        try {
            List<PollingWindow> windows = pollingWindowService.getWindowsForPoll(pollId);
            List<Map<String, Object>> windowsWithStatus = windows.stream()
                    .map(w -> {
                        Map<String, Object> windowData = new HashMap<>();
                        windowData.put("window", PollingWindowDTO.fromEntity(w));
                        windowData.put("status", w.getWindowStatus());
                        windowData.put("withinTimeWindow", w.isWithinTimeWindow());
                        windowData.put("isCurrentlyOpen", w.isCurrentlyOpen());
                        return windowData;
                    })
                    .collect(Collectors.toList());
            return ResponseEntity.ok(windowsWithStatus);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get a specific window with status
     */
    @Operation(summary = "Get Window by ID", description = "Retrieves detailed information for a specific polling window including status, times, creator, targeted groups/users, and current state (within time window, currently open, etc.).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Window details returned", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PollingWindowDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"Morning Session\", \"startTime\": \"2025-11-22T09:00:00\", \"endTime\": \"2025-11-22T12:00:00\", \"active\": true, \"windowStatus\": \"ACTIVE\", \"withinTimeWindow\": true, \"currentlyOpen\": true, \"creatorEmail\": \"admin@example.com\", \"targetIndividualUserEmails\": [\"user1@example.com\"]}"))),
            @ApiResponse(responseCode = "400", description = "Window not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Window not found\"}")))
    })
    @GetMapping("/{windowId}")
    public ResponseEntity<?> getWindow(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId) {
        try {
            PollingWindow window = pollingWindowService.getWindowById(windowId);
            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(Map.of(
                    "window", dto,
                    "status", window.getWindowStatus(),
                    "withinTimeWindow", window.isWithinTimeWindow(),
                    "isCurrentlyOpen", window.isCurrentlyOpen()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Update window end time
     */
    @Operation(summary = "Update End Time", description = "Updates the end time for a polling window. Useful for extending or shortening voting periods. Time must be in ISO_LOCAL_DATE_TIME format (yyyy-MM-ddTHH:mm:ss).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "End time successfully updated", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"End time updated\", \"window\": {\"id\": 1, \"endTime\": \"2025-11-22T15:00:00\"}}"))),
            @ApiResponse(responseCode = "400", description = "Invalid time format or window not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Invalid time format\"}")))
    })
    @PutMapping("/{windowId}/end-time")
    public ResponseEntity<?> updateEndTime(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "New end time in ISO format", required = true, content = @Content(examples = @ExampleObject(value = "{\"endTime\": \"2025-11-22T15:00:00\"}"))) @RequestBody Map<String, String> request) {
        try {
            String endTimeStr = request.get("endTime");
            if (endTimeStr == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "endTime is required"));
            }

            LocalDateTime endTime = LocalDateTime.parse(endTimeStr, DATE_FORMATTER);
            PollingWindow window = pollingWindowService.updateWindowEndTime(windowId, endTime);
            PollingWindowDTO dto = PollingWindowDTO.fromEntity(window);
            return ResponseEntity.ok(Map.of(
                    "window", dto,
                    "status", window.getWindowStatus(),
                    "message", "End time updated. Window auto-closed if new end time has passed."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Delete a polling window
     */
    @Operation(summary = "Delete Polling Window", description = "Permanently deletes a polling window. This removes all time-based voting restrictions associated with this window. Users will no longer be able to vote through this window.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Window successfully deleted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Polling window deleted\", \"windowId\": 1}"))),
            @ApiResponse(responseCode = "400", description = "Window not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Window not found\"}")))
    })
    @DeleteMapping("/{windowId}")
    public ResponseEntity<?> deletePollingWindow(
            @Parameter(description = "Polling window ID", required = true, example = "1") @PathVariable Long windowId) {
        try {
            pollingWindowService.deletePollingWindow(windowId);
            return ResponseEntity.ok(Map.of("message", "Polling window deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}