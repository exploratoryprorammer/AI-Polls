package onetoone.LiveDiscussion.dto;

import onetoone.Polling.model.Poll;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

public class DiscussionDetailResponse {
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

    @Schema(description = "Full poll object when available")
    private Poll poll;

    @Schema(description = "Host user details")
    private Map<String, String> hostUser;

    @Schema(description = "Participants list")
    private List<ParticipantResponse> participants;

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

    @Schema(description = "WebSocket endpoint for the discussion")
    private String websocketEndpoint;

    public DiscussionDetailResponse(Long id, String title, String description, String type,
            Long pollId, Poll poll, Map<String, String> hostUser,
            List<ParticipantResponse> participants, LocalDateTime createdAt,
            boolean active, long participantCount, long messageCount,
            LocalDateTime lastActivity, String websocketEndpoint) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.type = type;
        this.pollId = pollId;
        this.poll = poll;
        this.hostUser = hostUser;
        this.participants = participants;
        this.createdAt = createdAt;
        this.active = active;
        this.participantCount = participantCount;
        this.messageCount = messageCount;
        this.lastActivity = lastActivity;
        this.websocketEndpoint = websocketEndpoint;
    }

    // Getters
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

    public Poll getPoll() {
        return poll;
    }

    public Map<String, String> getHostUser() {
        return hostUser;
    }

    public List<ParticipantResponse> getParticipants() {
        return participants;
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

    public String getWebsocketEndpoint() {
        return websocketEndpoint;
    }
}