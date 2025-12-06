package onetoone.LiveDiscussion.dto;

import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public class CreateGeneralDiscussionRequest {
    @NotBlank
    @Size(max = 200)
    @Schema(description = "Title of the discussion", example = "Open Q&A")
    private String title;

    @Size(max = 2000)
    @Schema(description = "Optional description")
    private String description;

    @Schema(description = "Optional tags for the discussion")
    private List<String> tags;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}