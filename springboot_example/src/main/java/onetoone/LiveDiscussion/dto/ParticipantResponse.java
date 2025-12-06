package onetoone.LiveDiscussion.dto;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

public class ParticipantResponse {
    @Schema(description = "Participant email id")
    private String emailId;

    @Schema(description = "Participant name")
    private String name;

    @Schema(description = "When the participant joined")
    private LocalDateTime joinedAt;

    @Schema(description = "Whether participant is host")
    private boolean isHost;

    @Schema(description = "Whether participant is currently online")
    private boolean isOnline;

    @Schema(description = "Last seen timestamp")
    private LocalDateTime lastSeen;

    public ParticipantResponse(String emailId, String name, LocalDateTime joinedAt,
            boolean isHost, boolean isOnline, LocalDateTime lastSeen) {
        this.emailId = emailId;
        this.name = name;
        this.joinedAt = joinedAt;
        this.isHost = isHost;
        this.isOnline = isOnline;
        this.lastSeen = lastSeen;
    }

    // Getters
    public String getEmailId() {
        return emailId;
    }

    public String getName() {
        return name;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public boolean isHost() {
        return isHost;
    }

    public boolean isOnline() {
        return isOnline;
    }

    public LocalDateTime getLastSeen() {
        return lastSeen;
    }
}