package onetoone.Location.controller;

import onetoone.Location.dto.EligibilityRequest;
import onetoone.Location.dto.LocationRequest;
import onetoone.Location.service.LocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/location")
@Tag(name = "Location API", description = "Location verification for campus geofence. Validates that users are within ISU campus boundaries (42.0266°N, -93.6465°W, 2500m radius) before allowing votes. Required for all voting operations.")
public class LocationController {

    @Autowired
    private LocationService locationService;

    @Operation(summary = "Check Voting Eligibility", description = "Verifies if a user's location is within the ISU campus geofence and eligible to vote. Uses Haversine formula to calculate distance from campus center. Campus center: 42.0266°N, -93.6465°W. Radius: 2500 meters. Returns eligibility status, distance from center, and server timestamp.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Eligibility check completed successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = EligibilityRequest.class), examples = {
                    @ExampleObject(name = "Eligible", value = "{\"eligible\": true, \"distanceMeters\": 1250.5, \"rule\": \"WITHIN_CAMPUS_GEOFENCE\", \"serverTime\": \"2025-11-22T12:00:00Z\"}"),
                    @ExampleObject(name = "Not Eligible", value = "{\"eligible\": false, \"distanceMeters\": 3500.2, \"rule\": \"OUTSIDE_CAMPUS_GEOFENCE\", \"serverTime\": \"2025-11-22T12:00:00Z\"}")
            }))
    })
    @PostMapping("/eligibility")
    public EligibilityRequest checkEligibility(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "User's current location coordinates", required = true, content = @Content(schema = @Schema(implementation = LocationRequest.class), examples = @ExampleObject(value = "{\"lat\": 42.0266, \"lng\": -93.6465}"))) @RequestBody LocationRequest location) {
        return locationService.checkEligibility(location.getLat(), location.getLng());
    }
}
