package onetoone.LiveDiscussion.dto;

import java.time.LocalDateTime;
import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

public class MessageResponse {
    @Schema(description = "Message id")
    private Long id;

    @Schema(description = "Sender user details")
    private Map<String, String> user;

    @Schema(description = "Message content")
    private String content;

    @Schema(description = "Message type")
    private String messageType;

    @Schema(description = "Recipient email if message is private")
    private String recipientEmail;

    @Schema(description = "Timestamp of the message")
    private LocalDateTime timestamp;

    @Schema(description = "Whether the message has been edited")
    private boolean edited;

    public MessageResponse(Long id, Map<String, String> user, String content,
            String messageType, String recipientEmail,
            LocalDateTime timestamp, boolean edited) {
        this.id = id;
        this.user = user;
        this.content = content;
        this.messageType = messageType;
        this.recipientEmail = recipientEmail;
        this.timestamp = timestamp;
        this.edited = edited;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public Map<String, String> getUser() {
        return user;
    }

    public String getContent() {
        return content;
    }

    public String getMessageType() {
        return messageType;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isEdited() {
        return edited;
    }
}