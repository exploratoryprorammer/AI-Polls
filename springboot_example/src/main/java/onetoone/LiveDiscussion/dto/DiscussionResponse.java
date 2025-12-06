package onetoone.LiveDiscussion.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

public class DiscussionResponse {
    @Schema(description = "Discussion id")
    private Long id;

    @Schema(description = "Discussion title")
    private String title;

    @Schema(description = "Discussion description")
    private String description;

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

    @Schema(description = "WebSocket endpoint for the discussion")
    private String websocketEndpoint;

    @Schema(description = "Tags associated with the discussion")
    private List<String> tags;

    public DiscussionResponse(Long id, String title, String description, String type,
            Long pollId, Map<String, String> hostUser, LocalDateTime createdAt,
            boolean active, long participantCount, long messageCount,
            String websocketEndpoint, List<String> tags) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.pollId = pollId;
        this.hostUser = hostUser;
        this.createdAt = createdAt;
        this.active = active;
        this.participantCount = participantCount;
        this.messageCount = messageCount;
        this.websocketEndpoint = websocketEndpoint;
        this.tags = tags;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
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

    public String getWebsocketEndpoint() {
        return websocketEndpoint;
    }

    public List<String> getTags() {
        return tags;
    }
}
