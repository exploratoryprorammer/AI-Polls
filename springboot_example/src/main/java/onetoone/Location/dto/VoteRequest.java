package onetoone.Location.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public class VoteRequest {
    @Schema(description = "Optional option id for some poll types")
    private Integer optionId;

    @Schema(description = "Choice string for multiple-choice polls")
    private String choice;

    @Schema(description = "Numeric value for rating/yes-no polls")
    private Integer numericValue;

    @Schema(description = "Rank for ranking polls")
    private Integer rank;

    @NotNull
    @Schema(description = "Latitude of the voter", example = "42.0266")
    private Double lat;

    @NotNull
    @Schema(description = "Longitude of the voter", example = "-93.6480")
    private Double lng;

    public VoteRequest() {
    }

    // getters and setters
    public Integer getOptionId() {
        return optionId;
    }

    public void setOptionId(Integer optionId) {
        this.optionId = optionId;
    }

    public String getChoice() {
        return choice;
    }

    public void setChoice(String choice) {
        this.choice = choice;
    }

    public Integer getNumericValue() {
        return numericValue;
    }

    public void setNumericValue(Integer numericValue) {
        this.numericValue = numericValue;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public Double getLat() {
        return lat;
    }

    public void setLat(Double lat) {
        this.lat = lat;
    }

    public Double getLng() {
        return lng;
    }

    public void setLng(Double lng) {
        this.lng = lng;
    }
}
