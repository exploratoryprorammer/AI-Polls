package onetoone.LiveDiscussion.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

public class DiscussionSummaryResponse {
    @Schema(description = "Discussion id")
    private Long id;

    @Schema(description = "Discussion title")
    private String title;

    @Schema(description = "Discussion type")
    private String type;

    @Schema(description = "Associated poll id, if any")
    private Long pollId;

    @Schema(description = "Host user details")
    private Map<String, String> hostUser;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Whether discussion is active")
    private boolean active;

    @Schema(description = "Number of participants")
    private long participantCount;

    @Schema(description = "Number of messages")
    private long messageCount;

    @Schema(description = "Last activity timestamp")
    private LocalDateTime lastActivity;

    @Schema(description = "Tags associated with the discussion")
    private List<String> tags;

    public DiscussionSummaryResponse(Long id, String title, String type, Long pollId,
            Map<String, String> hostUser, LocalDateTime createdAt,
            boolean active, long participantCount, long messageCount,
            LocalDateTime lastActivity, List<String> tags) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.pollId = pollId;
        this.hostUser = hostUser;
        this.createdAt = createdAt;
        this.active = active;
        this.participantCount = participantCount;
        this.messageCount = messageCount;
        this.lastActivity = lastActivity;
        this.tags = tags;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getType() {
        return type;
    }

    public Long getPollId() {
        return pollId;
    }

    public Map<String, String> getHostUser() {
        return hostUser;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isActive() {
        return active;
    }

    public long getParticipantCount() {
        return participantCount;
    }

    public long getMessageCount() {
        return messageCount;
    }

    public LocalDateTime getLastActivity() {
        return lastActivity;
    }

    public List<String> getTags() {
        return tags;
    }
}