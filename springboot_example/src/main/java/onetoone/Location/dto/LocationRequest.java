package onetoone.Location.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public class LocationRequest {
    @NotNull
    @Schema(description = "Latitude of the location", example = "42.0266")
    private Double lat;

    @NotNull
    @Schema(description = "Longitude of the location", example = "-93.6480")
    private Double lng;

    public LocationRequest(Double lat, Double lng) {
        this.lat = lat;
        this.lng = lng;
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
