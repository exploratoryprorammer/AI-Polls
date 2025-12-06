package onetoone.LiveDiscussion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public class CreateDiscussionRequest {
    @NotBlank
    @Size(max = 200)
    @Schema(description = "Title of the discussion", example = "Campus Town Hall")
    private String title;

    @Size(max = 2000)
    @Schema(description = "Optional description of the discussion")
    private String description;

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
}
