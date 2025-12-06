package onetoone.LiveResults.controller;

import onetoone.LiveResults.dto.LiveResultsMessage;
import onetoone.LiveResults.service.LiveResultsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.annotation.SubscribeMapping;

import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/live-results")
@Tag(name = "Live Results API", description = "Real-time poll results broadcasting via WebSocket and HTTP. Subscribe to /topic/poll/{pollId} for live updates. Results automatically broadcast when votes are cast, polls are closed, or votes are deleted. WebSocket endpoint: ws://server:8080/ws (STOMP protocol)")
@CrossOrigin(origins = "*")
public class LiveResultsController {

    @Autowired
    private LiveResultsService liveResultsService;

    @Operation(summary = "Subscribe to Live Results (WebSocket)", description = "WebSocket subscription endpoint. When a client subscribes to /topic/poll/{pollId}, this sends the current poll results immediately. Subsequent updates are automatically broadcast when poll data changes.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Initial results snapshot sent to subscriber", content = @Content(mediaType = "application/json", schema = @Schema(implementation = LiveResultsMessage.class), examples = @ExampleObject(value = "{\"pollId\": 1, \"status\": \"ACTIVE\", \"totalVotes\": 20, \"distribution\": [{\"optionId\": 1, \"count\": 15, \"percent\": 75.0}, {\"optionId\": 0, \"count\": 5, \"percent\": 25.0}]}")))
    })
    @SubscribeMapping("/poll/{pollId}")
    public LiveResultsMessage sendInitialResults(
            @DestinationVariable Long pollId) {
        return liveResultsService.getResultsSnapshot(pollId);
    }

    @Operation(summary = "Get Poll Results (HTTP)", description = "Returns a snapshot of current poll results via HTTP GET request. Useful for initial data loading before subscribing to WebSocket, or for clients that don't need real-time updates. For live updates, subscribe to WebSocket topic /topic/poll/{pollId}.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll results snapshot returned", content = @Content(mediaType = "application/json", schema = @Schema(implementation = LiveResultsMessage.class), examples = @ExampleObject(value = "{\"pollId\": 1, \"status\": \"ACTIVE\", \"totalVotes\": 20, \"distribution\": [{\"optionId\": 1, \"count\": 15, \"percent\": 75.0}, {\"optionId\": 0, \"count\": 5, \"percent\": 25.0}]}"))),
            @ApiResponse(responseCode = "404", description = "Poll not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = LiveResultsMessage.class), examples = @ExampleObject(value = "{\"pollId\": 999, \"status\": \"NOT_FOUND\", \"totalVotes\": 0, \"distribution\": []}")))
    })
    @GetMapping("/poll/{pollId}")
    public LiveResultsMessage getPollResults(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId) {
        return liveResultsService.getResultsSnapshot(pollId);
    }

    /*
     * WebSocket message handler: allows a request to refresh by using WebSocket
     * to request send to: /app/poll/{pollId}/refresh
     * response broadcasts to: /topic/poll/{pollId}
     * optional manual refresh for testing
     */
    @MessageMapping("/poll/{pollId}/refresh")
    @SendTo("/topic/poll/{pollId}")
    public LiveResultsMessage refreshPollResults(@DestinationVariable Long pollId) {
        return liveResultsService.getResultsSnapshot(pollId);
    }
}