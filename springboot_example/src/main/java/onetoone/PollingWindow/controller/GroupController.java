package onetoone.PollingWindow.controller;

import onetoone.PollingWindow.dto.GroupResponseDTO;
import onetoone.PollingWindow.model.Group;
import onetoone.PollingWindow.service.GroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/groups")
@Tag(name = "Groups API", description = "Manage user groups for polling windows. Groups allow targeting specific sets of users for time-based voting. Supports group creation, member management, and batch operations.")
public class GroupController {

    @Autowired
    private GroupService groupService;

    @Operation(summary = "Create Group", description = "Creates a new group for organizing users in polling windows. Groups can be targeted by polling windows to control who can vote during specific time periods. Creator is automatically added as a member.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Group created successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupResponseDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"CS Students\", \"description\": \"Computer Science department students\", \"creatorEmail\": \"admin@example.com\", \"memberEmails\": [\"admin@example.com\"], \"createdAt\": \"2025-11-22T10:00:00\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request data", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Name and creatorEmail are required\"}")))
    })
    @PostMapping
    public ResponseEntity<?> createGroup(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Group details including name, optional description, and creator email", required = true, content = @Content(examples = @ExampleObject(value = "{\"name\": \"CS Students\", \"description\": \"Computer Science department students\", \"creatorEmail\": \"admin@example.com\"}"))) @RequestBody Map<String, String> request) {
        try {
            String name = request.get("name");
            String description = request.get("description");
            String creatorEmail = request.get("creatorEmail");

            if (name == null || creatorEmail == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Name and creatorEmail are required"));
            }

            Group group = groupService.createGroup(name, description, creatorEmail);
            GroupResponseDTO dto = GroupResponseDTO.fromEntity(group);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Add Member to Group", description = "Adds a single member to an existing group by email. Member will be included in any polling windows targeting this group.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Member successfully added", content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupResponseDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"CS Students\", \"memberEmails\": [\"admin@example.com\", \"student@example.com\"]}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request or group not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"memberEmail is required\"}")))
    })
    @PostMapping("/{groupId}/members")
    public ResponseEntity<?> addMember(
            @Parameter(description = "Group ID", required = true, example = "1") @PathVariable Long groupId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Member email to add", required = true, content = @Content(examples = @ExampleObject(value = "{\"memberEmail\": \"student@example.com\"}"))) @RequestBody Map<String, String> request) {
        try {
            String memberEmail = request.get("memberEmail");
            if (memberEmail == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "memberEmail is required"));
            }

            Group group = groupService.addMemberToGroup(groupId, memberEmail);
            GroupResponseDTO dto = GroupResponseDTO.fromEntity(group);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Add Multiple Members", description = "Adds multiple members to a group in a single operation (batch add). Useful for importing user lists or adding entire classes/departments.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Members successfully added", content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupResponseDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"CS Students\", \"memberEmails\": [\"admin@example.com\", \"student1@example.com\", \"student2@example.com\", \"student3@example.com\"]}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request or group not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"memberEmails is required\"}")))
    })
    @PostMapping("/{groupId}/members/batch")
    public ResponseEntity<?> addMultipleMembers(
            @Parameter(description = "Group ID", required = true, example = "1") @PathVariable Long groupId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Set of member emails to add", required = true, content = @Content(examples = @ExampleObject(value = "{\"memberEmails\": [\"student1@example.com\", \"student2@example.com\", \"student3@example.com\"]}"))) @RequestBody Map<String, Set<String>> request) {
        try {
            Set<String> memberEmails = request.get("memberEmails");
            if (memberEmails == null || memberEmails.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "memberEmails are required"));
            }

            Group group = groupService.addMultipleMembersToGroup(groupId, memberEmails);
            GroupResponseDTO dto = GroupResponseDTO.fromEntity(group);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Remove a member from a group
     */
    @Operation(summary = "Remove Member from Group", description = "Removes a member from a group. Member will no longer be included in polling windows targeting this group.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Member successfully removed", content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupResponseDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"CS Students\", \"memberEmails\": [\"admin@example.com\"]}"))),
            @ApiResponse(responseCode = "400", description = "Group or member not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Member not found in group\"}")))
    })
    @DeleteMapping("/{groupId}/members/{memberEmail}")
    public ResponseEntity<?> removeMember(
            @Parameter(description = "Group ID", required = true, example = "1") @PathVariable Long groupId,
            @Parameter(description = "Member email to remove", required = true, example = "student@example.com") @PathVariable String memberEmail) {
        try {
            Group group = groupService.removeMemberFromGroup(groupId, memberEmail);
            GroupResponseDTO dto = GroupResponseDTO.fromEntity(group);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all groups created by a user
     */
    @Operation(summary = "Get Groups by Creator", description = "Retrieves all groups created by a specific user. Useful for managing groups owned by an administrator or instructor.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of groups returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"groups\": [{\"id\": 1, \"name\": \"CS Students\", \"description\": \"Computer Science students\", \"creatorEmail\": \"admin@example.com\", \"memberCount\": 25}]}")))
    })
    @GetMapping("/creator/{email}")
    public ResponseEntity<?> getGroupsByCreator(
            @Parameter(description = "Creator's email ID", required = true, example = "admin@example.com") @PathVariable String email) {
        try {
            List<Group> groups = groupService.getGroupsByCreator(email);
            List<GroupResponseDTO> dtos = groups.stream()
                    .map(GroupResponseDTO::fromEntity)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all groups a user is a member of
     */
    @Operation(summary = "Get Groups by Member", description = "Retrieves all groups where a specific user is a member. Useful for determining which polling windows a user has access to.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of groups returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"groups\": [{\"id\": 1, \"name\": \"CS Students\", \"description\": \"Computer Science students\", \"creatorEmail\": \"admin@example.com\", \"memberCount\": 25}, {\"id\": 2, \"name\": \"Math Club\", \"memberCount\": 15}]}")))
    })
    @GetMapping("/member/{email}")
    public ResponseEntity<?> getGroupsForUser(
            @Parameter(description = "Member's email ID", required = true, example = "student@example.com") @PathVariable String email) {
        try {
            List<Group> groups = groupService.getGroupsForUser(email);
            List<GroupResponseDTO> dtos = groups.stream()
                    .map(GroupResponseDTO::fromEntity)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get a specific group
     */
    @Operation(summary = "Get Group by ID", description = "Retrieves detailed information for a specific group including all members, creator, description, and creation date.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Group details returned", content = @Content(mediaType = "application/json", schema = @Schema(implementation = GroupResponseDTO.class), examples = @ExampleObject(value = "{\"id\": 1, \"name\": \"CS Students\", \"description\": \"Computer Science department students\", \"creatorEmail\": \"admin@example.com\", \"memberEmails\": [\"admin@example.com\", \"student1@example.com\", \"student2@example.com\"], \"createdAt\": \"2025-11-22T10:00:00\"}"))),
            @ApiResponse(responseCode = "400", description = "Group not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Group not found\"}")))
    })
    @GetMapping("/{groupId}")
    public ResponseEntity<?> getGroup(
            @Parameter(description = "Group ID", required = true, example = "1") @PathVariable Long groupId) {
        try {
            Group group = groupService.getGroupById(groupId);
            GroupResponseDTO dto = GroupResponseDTO.fromEntity(group);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all groups
     */
    @Operation(summary = "List All Groups", description = "Retrieves a list of all groups in the system. Returns summary information including group name, creator, and member count.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of all groups returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"groups\": [{\"id\": 1, \"name\": \"CS Students\", \"description\": \"Computer Science students\", \"creatorEmail\": \"admin@example.com\", \"memberCount\": 25}, {\"id\": 2, \"name\": \"Math Club\", \"description\": \"Mathematics enthusiasts\", \"creatorEmail\": \"prof@example.com\", \"memberCount\": 15}]}")))
    })
    @GetMapping
    public ResponseEntity<?> getAllGroups() {
        try {
            List<Group> groups = groupService.getAllGroups();
            List<GroupResponseDTO> dtos = groups.stream()
                    .map(GroupResponseDTO::fromEntity)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Delete a group
     */
    @Operation(summary = "Delete Group", description = "Permanently deletes a group. This removes the group from all polling windows that target it. Members are not deleted, only the group association.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Group successfully deleted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Group deleted\", \"groupId\": 1}"))),
            @ApiResponse(responseCode = "400", description = "Group not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Group not found\"}")))
    })
    @DeleteMapping("/{groupId}")
    public ResponseEntity<?> deleteGroup(
            @Parameter(description = "Group ID", required = true, example = "1") @PathVariable Long groupId) {
        try {
            groupService.deleteGroup(groupId);
            return ResponseEntity.ok(Map.of("message", "Group deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}