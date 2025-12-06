package onetoone.Polling.controller;

import onetoone.LiveResults.controller.LiveResultsController;
import onetoone.LiveResults.service.LiveResultsService;
import onetoone.Location.dto.VoteRequest;
import onetoone.Polling.model.*;
import onetoone.Polling.repository.PollRepository;
import onetoone.Location.service.LocationService;
import onetoone.Polling.service.PollService;
import onetoone.Users.repository.UserRepository;
import onetoone.Polling.model.PollModerator;
//import onetoone.Polling.util.ModeratorUtils;
import onetoone.Polling.dto.ModeratorAssignmentDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/polls")
@Tag(name = "Polling", description = "Create and manage polls, submit votes and view results")
public class PollController {

    @Autowired
    private PollService pollService;

    @Autowired
    private PollRepository pollRepository;

    @Autowired
    private LocationService locationService;

    @Autowired
    private LiveResultsService liveResultsService;

    @Autowired
    private UserRepository userRepository;

    // Create endpoints for each poll type
    @Operation(summary = "Create Yes/No poll", description = "Create a poll of type Yes/No")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Poll created"),
            @ApiResponse(responseCode = "400", description = "Bad request")
    })
    @PostMapping("/yesno")
    public YesNoPoll createYesNoPoll(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String context = (String) body.get("context"); // NEW
        String visibilityStr = (String) body.getOrDefault("visibility", "PUBLIC");
        Poll.Visibility visibility = Poll.Visibility.valueOf(visibilityStr.toUpperCase());

        // get owners emailId from request body
        String ownerEmail = (String) body.get("emailId");

        YesNoPoll p = new YesNoPoll(title);
        p.setContext(context); // NEW
        p.setVisibility(visibility);
        p.setCreatedAt(LocalDateTime.now());

        YesNoPoll created = (YesNoPoll) pollService.createPoll(p, ownerEmail);

        // moderator assignments if provided
        if (body.containsKey("moderators")) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> mods = (List<Map<String, String>>) body.get("moderators");
            for (Map<String, String> m : mods) {
                String modEmail = m.get("moderatorEmail");

                // Check if moderator exists first
                if (!userRepository.existsById(modEmail)) {
                    System.err.println("Skipping moderator - user not found: " + modEmail);
                    continue;
                }

                ModeratorAssignmentDTO dto = new ModeratorAssignmentDTO();
                dto.setModeratorEmail(modEmail);
                dto.setDuration(m.get("duration"));

                try {
                    pollService.assignModerator(created.getId(), ownerEmail, dto);
                } catch (Exception e) {
                    System.err.println("Moderator assignment failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        return created;

    }

    @Operation(summary = "Create Rating poll", description = "Create a rating poll")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Poll created"),
            @ApiResponse(responseCode = "400", description = "Bad request")
    })
    @PostMapping("/rating")
    public RatingPoll createRatingPoll(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String context = (String) body.get("context"); // NEW
        String visibilityStr = (String) body.getOrDefault("visibility", "PUBLIC");
        Poll.Visibility visibility = Poll.Visibility.valueOf(visibilityStr.toUpperCase());

        // get owners emailId from request body
        String ownerEmail = (String) body.get("emailId");

        RatingPoll p = new RatingPoll(title);
        p.setContext(context); // NEW
        p.setVisibility(visibility);
        p.setCreatedAt(LocalDateTime.now());

        RatingPoll created = (RatingPoll) pollService.createPoll(p, ownerEmail);

        // moderator assignments if provided
        if (body.containsKey("moderators")) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> mods = (List<Map<String, String>>) body.get("moderators");
            for (Map<String, String> m : mods) {
                String modEmail = m.get("moderatorEmail");

                // Check if moderator exists first
                if (!userRepository.existsById(modEmail)) {
                    System.err.println("Skipping moderator - user not found: " + modEmail);
                    continue;
                }

                ModeratorAssignmentDTO dto = new ModeratorAssignmentDTO();
                dto.setModeratorEmail(modEmail);
                dto.setDuration(m.get("duration"));

                try {
                    pollService.assignModerator(created.getId(), ownerEmail, dto);
                } catch (Exception e) {
                    System.err.println("Moderator assignment failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        return created;
    }

    @Operation(summary = "Create Multiple Choice Poll", description = "Creates a new Multiple Choice poll with options. Supports PUBLIC or PRIVATE visibility. For PRIVATE polls, an access code is generated and emailed to the owner.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll created successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = MultipleChoicePoll.class))),
            @ApiResponse(responseCode = "400", description = "Bad request - invalid poll data")
    })
    @PostMapping("/multiple")
    public MultipleChoicePoll createMultipleChoicePoll(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Multiple choice poll details including title, options, optional context, visibility, owner emailId, and optional moderators", required = true, content = @Content(examples = @ExampleObject(value = "{\"title\": \"Which color do you prefer?\", \"options\": [\"Red\", \"Blue\", \"Green\"], \"context\": \"Marketing survey for logo redesign\", \"emailId\": \"owner@example.com\", \"visibility\": \"PUBLIC\"}"))) @RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String context = (String) body.get("context"); // NEW
        @SuppressWarnings("unchecked")
        List<String> options = (List<String>) body.getOrDefault("options", Collections.emptyList());
        String visibilityStr = body.containsKey("visibility") ? (String) body.get("visibility") : "PUBLIC";
        Poll.Visibility visibility = Poll.Visibility.valueOf(visibilityStr.toUpperCase());

        // get owners emailId from request body
        String ownerEmail = (String) body.get("emailId");

        MultipleChoicePoll p = new MultipleChoicePoll(title, options);
        p.setContext(context); // NEW
        p.setVisibility(visibility);
        p.setCreatedAt(LocalDateTime.now());

        MultipleChoicePoll created = (MultipleChoicePoll) pollService.createPoll(p, ownerEmail);

        // moderator assignments if provided
        if (body.containsKey("moderators")) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> mods = (List<Map<String, String>>) body.get("moderators");
            for (Map<String, String> m : mods) {
                String modEmail = m.get("moderatorEmail");

                // Check if moderator exists first
                if (!userRepository.existsById(modEmail)) {
                    System.err.println("Skipping moderator - user not found: " + modEmail);
                    continue;
                }

                ModeratorAssignmentDTO dto = new ModeratorAssignmentDTO();
                dto.setModeratorEmail(modEmail);
                dto.setDuration(m.get("duration"));

                try {
                    pollService.assignModerator(created.getId(), ownerEmail, dto);
                } catch (Exception e) {
                    System.err.println("Moderator assignment failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        return created;
    }

    @Operation(summary = "Create Ranking Poll", description = "Creates a new Ranking poll where users rank all options in order of preference. Uses Borda count scoring method for results. Supports PUBLIC or PRIVATE visibility.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ranking poll created successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = RankingPoll.class))),
            @ApiResponse(responseCode = "400", description = "Bad request - invalid poll data")
    })
    @PostMapping("/ranking")
    public RankingPoll createRankingPoll(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Ranking poll details including title, options to rank, optional context, visibility, owner emailId, and optional moderators", required = true, content = @Content(examples = @ExampleObject(value = "{\"title\": \"Rank your favorite fruits\", \"options\": [\"Apple\", \"Banana\", \"Orange\"], \"context\": \"Dining Services menu planning survey\", \"emailId\": \"owner@example.com\", \"visibility\": \"PRIVATE\"}"))) @RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String context = (String) body.get("context"); // NEW
        @SuppressWarnings("unchecked")
        List<String> options = (List<String>) body.getOrDefault("options", Collections.emptyList());
        String visibilityStr = body.containsKey("visibility") ? (String) body.get("visibility") : "PUBLIC";
        Poll.Visibility visibility = Poll.Visibility.valueOf(visibilityStr.toUpperCase());

        // get owners emailId from request body
        String ownerEmail = (String) body.get("emailId");

        RankingPoll p = new RankingPoll(title, options);
        p.setContext(context); // NEW
        p.setVisibility(visibility);
        p.setCreatedAt(LocalDateTime.now());

        RankingPoll created = (RankingPoll) pollService.createPoll(p, ownerEmail);

        // moderator assignments if provided
        if (body.containsKey("moderators")) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> mods = (List<Map<String, String>>) body.get("moderators");
            for (Map<String, String> m : mods) {
                String modEmail = m.get("moderatorEmail");

                // Check if moderator exists first
                if (!userRepository.existsById(modEmail)) {
                    System.err.println("Skipping moderator - user not found: " + modEmail);
                    continue;
                }

                ModeratorAssignmentDTO dto = new ModeratorAssignmentDTO();
                dto.setModeratorEmail(modEmail);
                dto.setDuration(m.get("duration"));

                try {
                    pollService.assignModerator(created.getId(), ownerEmail, dto);
                } catch (Exception e) {
                    System.err.println("Moderator assignment failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
        return created;
    }

    @Operation(summary = "Get All Polls", description = "Returns all PUBLIC polls if no emailId provided. If emailId is provided, returns all PUBLIC polls plus PRIVATE polls where the user is a member or owner.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of accessible polls returned", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Poll.class))),
            @ApiResponse(responseCode = "500", description = "Server error")
    })
    @GetMapping
    public List<Poll> getAllPolls(
            @Parameter(description = "Optional user email ID to include private polls they have access to", example = "user@example.com") @RequestParam(required = false) String emailId) {

        List<Poll> allPolls = pollRepository.findAll();

        if (emailId == null || emailId.isEmpty()) {
            // return only public polls if no emailId provided
            return allPolls.stream()
                    .filter(p -> p.getVisibility() == Poll.Visibility.PUBLIC)
                    .collect(Collectors.toList());
        }

        // return public polls and private polls where user is member/owner
        return allPolls.stream()
                .filter(p -> p.getVisibility() == Poll.Visibility.PUBLIC ||
                        (pollService.isOwner(p.getId(), emailId) ||
                                pollService.isMember(p.getId(), emailId)))
                .collect(Collectors.toList());
    }

    @Operation(summary = "Get Poll by ID", description = "Retrieves a specific poll by ID. For PUBLIC polls, no authentication required. For PRIVATE polls, emailId must be provided and user must be a member or owner.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll details returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"id\": 1, \"title\": \"Do you like coffee?\", \"type\": \"YES_NO\", \"active\": true, \"visibility\": \"PUBLIC\"}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not a member of this private poll", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied. Not a member of this poll.\"}"))),
            @ApiResponse(responseCode = "404", description = "Poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Poll not found\"}")))
    })
    @GetMapping("/{id}")
    public Object getPoll(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long id,
            @Parameter(description = "User email ID (required for PRIVATE polls)", example = "user@example.com") @RequestParam(required = false) String emailId) {

        Optional<Poll> pollOpt = pollService.findPoll(id);
        if (pollOpt.isEmpty()) {
            return Map.of("error", "Poll not found");
        }

        Poll poll = pollOpt.get();

        // public polls: everyone can see
        if (poll.getVisibility() == Poll.Visibility.PUBLIC) {
            return poll;
        }

        // private polls: only members/owner can see
        if (poll.getVisibility() == Poll.Visibility.PRIVATE) {
            if (emailId == null || emailId.isEmpty()) {
                return Map.of("error", "emailId required for private polls");
            }

            if (!pollService.isOwner(poll.getId(), emailId) &&
                    !pollService.isMember(poll.getId(), emailId)) {
                return Map.of("error", "Access denied. Not a member of this poll.");
            }

            return poll;
        }

        return poll;
    }

    @Operation(summary = "Submit Ranking Votes", description = "Submits ranking votes for a RANKING poll. All options must be ranked exactly once (ranks 1 to N). Location data required in at least the first VoteRequest entry for geofence verification.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Ranking votes successfully submitted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Ranking submitted\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid ranking data, missing ranks, or location outside geofence", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"All options must be ranked exactly once\"}")))
    })
    @PostMapping("/{pollId}/vote/ranking")
    public ResponseEntity<?> submitRanking(
            @Parameter(description = "Poll ID", required = true, example = "4") @PathVariable Long pollId,
            @Parameter(description = "Voter's email ID", required = true, example = "user@example.com") @RequestParam String userId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "List of ranking votes with choice, rank, and location data", required = true, content = @Content(examples = @ExampleObject(value = "[{\"choice\": \"Apple\", \"rank\": 1, \"lat\": 42.0266, \"lng\": -93.6465}, {\"choice\": \"Banana\", \"rank\": 2, \"lat\": 42.0266, \"lng\": -93.6465}, {\"choice\": \"Orange\", \"rank\": 3, \"lat\": 42.0266, \"lng\": -93.6465}]"))) @RequestBody List<VoteRequest> rankingVotes) {

        try {
            if (rankingVotes.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Empty ranking list"));
            }

            // fetch the poll to validate options
            Optional<Poll> pollOpt = pollService.findPoll(pollId);
            if (pollOpt.isEmpty() || !(pollOpt.get() instanceof RankingPoll)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Poll not found or not a ranking poll"));
            }

            RankingPoll rankingPoll = (RankingPoll) pollOpt.get();
            List<String> pollOptions = rankingPoll.getOptions();

            // check if poll is private and user is member
            Poll poll = pollOpt.get();
            if (poll.getVisibility() == Poll.Visibility.PRIVATE) {
                if (!pollService.isOwner(pollId, userId) && !pollService.isMember(pollId, userId)) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(Map.of("error",
                                    "Access denied, user must be a member of the poll to vote on private polls."));
                }
            }

            // check length
            if (rankingVotes.size() != pollOptions.size()) {
                return ResponseEntity.badRequest().body(Map.of("error", "You must rank all options"));
            }

            // check content
            Set<String> votedOptions = new HashSet<>();
            Set<Integer> ranks = new HashSet<>();
            for (VoteRequest vr : rankingVotes) {
                votedOptions.add(vr.getChoice());
                ranks.add(vr.getRank());
            }

            if (!votedOptions.containsAll(pollOptions) || ranks.size() != pollOptions.size() ||
                    !ranks.containsAll(
                            IntStream.rangeClosed(1, pollOptions.size()).boxed().collect(Collectors.toSet()))) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Ranking list invalid: must rank all options 1..N exactly once"));
            }

            // validate location for first vote
            VoteRequest first = rankingVotes.get(0);
            locationService.validateLocation(first.getLat(), first.getLng());

            // convert VoteRequest list to Vote list
            List<Vote> votes = new ArrayList<>();
            for (VoteRequest vr : rankingVotes) {
                votes.add(new Vote(userId, vr.getChoice(), vr.getRank()));
            }

            pollService.addRankingVotes(pollId, votes);

            // broadcast live results update
            liveResultsService.broadcastResults(pollId);

            return ResponseEntity.ok(Map.of("message", "Ranking submitted"));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        }
    }

    // cast a vote with location verification
    // Generic vote endpoint for Yes/No, Rating, Multiple Choice
    @Operation(summary = "Cast a Vote", description = "Submits a vote for Yes/No, Rating, or Multiple Choice polls. Requires location data for campus geofence verification. User must provide either numericValue (for YES_NO/RATING) or choice (for MULTIPLE_CHOICE) as query parameter.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vote successfully recorded", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Vote added\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid vote data or location outside geofence", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Location outside campus geofence\"}"))),
            @ApiResponse(responseCode = "403", description = "Not a member of private poll", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied\"}")))
    })
    @PostMapping("/{pollId}/vote")
    public Map<String, Object> vote(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "Voter's email ID", required = true, example = "user@example.com") @RequestParam String userId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Vote request with location data for geofence verification", required = true, content = @Content(schema = @Schema(implementation = VoteRequest.class), examples = @ExampleObject(value = "{\"lat\": 42.0266, \"lng\": -93.6465}"))) @RequestBody VoteRequest voteRequest,
            @Parameter(description = "Numeric value for YES_NO (1=Yes, 0=No) or RATING (1-5) polls", example = "1") @RequestParam(required = false) Integer numericValue,
            @Parameter(description = "Choice string for MULTIPLE_CHOICE polls", example = "Red") @RequestParam(required = false) String choice) {

        Map<String, Object> res = new HashMap<>();
        try {

            // check if poll is private and user is member
            Optional<Poll> pollOpt = pollService.findPoll(pollId);
            if (pollOpt.isPresent()) {
                Poll poll = pollOpt.get();
                if (poll.getVisibility() == Poll.Visibility.PRIVATE) {
                    if (!pollService.isOwner(pollId, userId) && !pollService.isMember(pollId, userId)) {
                        res.put("error",
                                "Access denied, the user must be a member of this poll to vote on private polls.");
                        return res;
                    }
                }
            }

            // validate user location
            locationService.validateLocation(voteRequest.getLat(), voteRequest.getLng());

            Vote vote;
            if (numericValue != null) {
                vote = new Vote(userId, numericValue); // Yes/No or Rating
            } else if (choice != null) {
                vote = new Vote(userId, choice); // Multiple Choice
            } else {
                throw new IllegalArgumentException("Invalid vote payload: provide numericValue OR choice.");
            }

            vote.setLatitude(voteRequest.getLat());
            vote.setLongitude(voteRequest.getLng());

            pollService.addVote(pollId, vote);

            // broadcast live results update
            liveResultsService.broadcastResults(pollId);

            res.put("message", "Vote added");
            return res;

        } catch (Exception e) {
            res.put("error", e.getMessage());
            return res;
        }
    }

    @Operation(summary = "Get User's Vote", description = "Retrieves the vote a user cast for a poll. For non-ranking polls, returns single vote. For ranking polls, returns complete ranking with all choices and ranks.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vote details returned or message if user hasn't voted", content = @Content(mediaType = "application/json", examples = {
                    @ExampleObject(name = "Single Vote", value = "{\"id\": 101, \"userId\": \"user@example.com\", \"choice\": \"Yes\", \"numericValue\": 1, \"rank\": null}"),
                    @ExampleObject(name = "Ranking Vote", value = "{\"pollId\": 4, \"userId\": \"user@example.com\", \"ranking\": [{\"choice\": \"Apple\", \"rank\": 1}, {\"choice\": \"Banana\", \"rank\": 2}]}"),
                    @ExampleObject(name = "No Vote", value = "{\"message\": \"User has not voted on this poll yet.\"}")
            })),
            @ApiResponse(responseCode = "404", description = "Poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Poll not found\"}")))
    })
    @GetMapping("/{pollId}/user/{userId}")
    public Object getUserVote(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User's email ID", required = true, example = "user@example.com") @PathVariable String userId) {
        Optional<Poll> pollOpt = pollService.findPoll(pollId);
        if (pollOpt.isEmpty())
            return Map.of("error", "poll not found");
        Poll poll = pollOpt.get();

        if ("RANKING".equals(poll.getType())) {
            List<Vote> votes = pollService.getRankingVotesForUser(pollId, userId);
            if (votes.isEmpty())
                return Map.of("message", "User has not voted on this poll yet.");
            List<Map<String, Object>> ranking = votes.stream()
                    .map(v -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("choice", v.getChoice());
                        m.put("rank", v.getRank());
                        return m;
                    })
                    .toList();
            Map<String, Object> response = new HashMap<>();
            response.put("pollId", pollId);
            response.put("userId", userId);
            response.put("ranking", ranking);
            return response;
        } else {
            Vote vote = pollService.getUserVote(pollId, userId);
            if (vote == null)
                return Map.of("message", "User has not voted on this poll yet.");
            Map<String, Object> voteResponse = new HashMap<>();
            voteResponse.put("id", vote.getId());
            voteResponse.put("userId", vote.getUserId());
            voteResponse.put("choice", vote.getChoice());
            voteResponse.put("numericValue", vote.getNumericValue());
            voteResponse.put("rank", vote.getRank());
            return voteResponse;
        }
    }

    // results endpoint - delegates to service and chooses strategy by poll type
    @Operation(summary = "Get Poll Results", description = "Returns poll results based on poll type. YES_NO: vote counts and percentages. RATING: average rating and distribution. MULTIPLE_CHOICE: vote counts per option. RANKING: Borda count scores. For PRIVATE polls, emailId is required and user must be a member/owner.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll results returned (format varies by poll type)", content = @Content(mediaType = "application/json", examples = {
                    @ExampleObject(name = "YES_NO Results", value = "{\"totalVotes\": 20, \"yesVotes\": 15, \"noVotes\": 5, \"yesPercentage\": 75.0, \"noPercentage\": 25.0}"),
                    @ExampleObject(name = "RATING Results", value = "{\"totalVotes\": 25, \"averageRating\": 4.3, \"distribution\": {\"1\": 1, \"2\": 2, \"3\": 3, \"4\": 8, \"5\": 11}}"),
                    @ExampleObject(name = "RANKING Results", value = "{\"totalVotes\": 5, \"scores\": [{\"choice\": \"Apple\", \"score\": 25}, {\"choice\": \"Banana\", \"score\": 10}, {\"choice\": \"Orange\", \"score\": 5}]}")
            })),
            @ApiResponse(responseCode = "403", description = "Access denied - not a member of private poll", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied\"}"))),
            @ApiResponse(responseCode = "404", description = "Poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Poll not found\"}")))
    })
    @GetMapping("/{pollId}/results")
    public Object getResults(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User email ID (required for PRIVATE polls)", example = "user@example.com") @RequestParam(required = false) String emailId) {
        Optional<Poll> op = pollService.findPoll(pollId);
        if (op.isEmpty())
            return Map.of("error", "poll not found");

        Poll poll = op.get();

        // check if private poll
        if (poll.getVisibility() == Poll.Visibility.PRIVATE) {
            if (emailId == null || emailId.isEmpty()) {
                return Map.of("error", "emailId required for private polls");
            }
            if (!pollService.isOwner(pollId, emailId) && !pollService.isMember(pollId, emailId)) {
                return Map.of("error", "Access denied, the user is not a member of this poll.");
            }
        }

        String type = poll.getType();
        switch (type) {
            case "YES_NO":
                return pollService.getYesNoStats(pollId);
            case "RATING":
                return pollService.getRatingStats(pollId);
            case "MULTIPLE_CHOICE":
                // fetch options from concrete type
                MultipleChoicePoll mcp = (MultipleChoicePoll) poll;
                return pollService.getMultipleChoiceStats(pollId, mcp.getOptions());
            case "RANKING":
                RankingPoll r = (RankingPoll) poll;
                return pollService.getRankingStats(pollId, r.getOptions().size());
            default:
                return Map.of("error", "unknown poll type");
        }
    }

    // close poll
    @Operation(summary = "Close Poll", description = "Closes a poll to prevent further voting. Sets the poll's active status to false and triggers a live results broadcast.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll successfully closed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"poll closed\"}"))),
            @ApiResponse(responseCode = "404", description = "Poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Poll not found\"}")))
    })
    @PutMapping("/{pollId}/close")
    public Map<String, String> closePoll(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId) {
        Map<String, String> res = new HashMap<>();
        Optional<Poll> op = pollService.findPoll(pollId);
        if (op.isEmpty()) {
            res.put("error", "not found");
            return res;
        }
        Poll p = op.get();
        p.setActive(false);
        pollRepository.save(p);

        // broadcast that status changed to closed
        liveResultsService.broadcastResults(pollId);
        res.put("message", "poll closed");
        return res;
    }

    @Operation(summary = "Delete User's Vote", description = "Deletes all votes for a specified user in a poll, including ranking votes. Triggers a live results broadcast after deletion.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vote successfully deleted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Vote deleted\"}"))),
            @ApiResponse(responseCode = "404", description = "Poll or vote not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Vote not found\"}")))
    })
    @DeleteMapping("/{pollId}/user/{userId}")
    public Map<String, String> deleteUserVote(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User's email ID", required = true, example = "user@example.com") @PathVariable String userId) {
        Map<String, String> res = new HashMap<>();
        Optional<Poll> pollOpt = pollService.findPoll(pollId);
        if (pollOpt.isEmpty()) {
            res.put("error", "Poll not found");
            return res;
        }
        Poll poll = pollOpt.get();
        boolean isRanking = "RANKING".equals(poll.getType());

        try {
            boolean deleted = pollService.deleteUserVote(pollId, userId, isRanking);
            if (deleted) {
                // broadcast updated results
                liveResultsService.broadcastResults(pollId);
                res.put("message", "Vote deleted");
            } else {
                res.put("error", "Vote not found");
            }
        } catch (Exception e) {
            res.put("error", e.getMessage());
        }
        return res;
    }

    @Operation(summary = "Join Private Poll", description = "Joins a PRIVATE poll using an access code. Adds the user as a member, granting voting and viewing rights.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully joined the poll", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"pollId\": 4, \"title\": \"Rank your favorite fruits\", \"visibility\": \"PRIVATE\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid access code or missing parameters", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Invalid access code.\"}")))
    })
    @PostMapping("/join")
    public Map<String, Object> joinPoll(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Access code and user email", required = true, content = @Content(examples = @ExampleObject(value = "{\"code\": \"ABC123\", \"emailId\": \"user@example.com\"}"))) @RequestBody Map<String, String> body) {
        String code = body.get("code");
        String emailId = body.get("emailId");

        Map<String, Object> response = new HashMap<>();

        if (code == null || code.isEmpty()) {
            response.put("error", "Access code required");
            return response;
        }

        if (emailId == null || emailId.isEmpty()) {
            response.put("error", "emailId required");
            return response;
        }

        try {
            Poll poll = pollService.joinPoll(code, emailId);
            response.put("pollId", poll.getId());
            response.put("title", poll.getTitle());
            response.put("visibility", poll.getVisibility().toString());
            return response;
        } catch (IllegalArgumentException e) {
            response.put("error", e.getMessage());
            return response;
        }
    }

    @Operation(summary = "Rotate Private Poll Access Code", description = "Generates a new access code for a PRIVATE poll. Only the poll owner can rotate the code. The new code is emailed to the owner and invalidates the old code.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Access code successfully rotated", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"accessCode\": \"NEW_CODE78\"}"))),
            @ApiResponse(responseCode = "400", description = "Bad request or not authorized", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Only poll owner can rotate access code.\"}")))
    })
    @PostMapping("/{id}/rotate-code")
    public Map<String, String> rotateAccessCode(
            @Parameter(description = "Poll ID", required = true, example = "4") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Owner's email ID", required = true, content = @Content(examples = @ExampleObject(value = "{\"emailId\": \"owner@example.com\"}"))) @RequestBody Map<String, String> body) {

        String emailId = body.get("emailId");

        Map<String, String> response = new HashMap<>();

        if (emailId == null || emailId.isEmpty()) {
            response.put("error", "emailId required");
            return response;
        }

        try {
            String newCode = pollService.rotateAccessCode(id, emailId);
            response.put("accessCode", newCode);
            return response;
        } catch (IllegalArgumentException e) {
            response.put("error", e.getMessage());
            return response;
        }
    }

    @Operation(summary = "Get Private Poll Access Code", description = "Retrieves the current access code for a PRIVATE poll. Only the poll owner can retrieve the access code.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Access code returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"accessCode\": \"ABC123\"}"))),
            @ApiResponse(responseCode = "400", description = "Access denied or poll not found", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only poll owner can retrieve the code\"}")))
    })
    @GetMapping("/{pollId}/access-code")
    public Map<String, String> getAccessCode(
            @Parameter(description = "Poll ID", required = true, example = "4") @PathVariable Long pollId,
            @Parameter(description = "Owner's email ID", required = true, example = "owner@example.com") @RequestParam String emailId) {
        Map<String, String> response = new HashMap<>();
        if (emailId == null || emailId.isEmpty()) {
            response.put("error", "emailId required");
            return response;
        }

        try {
            String code = pollService.getAccessCode(pollId, emailId); // only owner can access
            response.put("accessCode", code);
            return response;
        } catch (IllegalArgumentException e) {
            response.put("error", e.getMessage());
            return response;
        }
    }

    /* ------------------------------------------------------------ */
    /* ACCESS LEVEL ENDPOINTS */
    /* ------------------------------------------------------------ */

    // edit a poll (owner or moderator)
    @Operation(summary = "Edit Poll", description = "Updates poll title and/or context. Only the poll owner or an active moderator can edit. Embedding is automatically regenerated after edit.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll successfully updated", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Poll updated successfully\", \"pollId\": 1, \"title\": \"Updated title\", \"type\": \"MULTIPLE_CHOICE\"}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not owner or moderator", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only owner or moderator can edit\"}")))
    })
    @PutMapping("/{pollId}/edit")
    public ResponseEntity<?> editPoll(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User's email ID (owner or moderator)", required = true, example = "owner@example.com") @RequestParam String emailId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Fields to update (title and/or context)", required = true, content = @Content(examples = @ExampleObject(value = "{\"title\": \"Updated title\", \"context\": \"New context\"}"))) @RequestBody Map<String, Object> updates) {

        try {
            Poll updatedPoll = pollService.updatePoll(pollId, emailId, updates);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Poll updated successfully");
            response.put("pollId", updatedPoll.getId());
            response.put("title", updatedPoll.getTitle());
            response.put("type", updatedPoll.getType());

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to update poll: " + e.getMessage()));
        }
    }

    // delete a poll (owner only)
    @Operation(summary = "Delete Poll", description = "Permanently deletes a poll and all associated data (votes, moderators, polling windows). Only the poll owner can delete.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Poll successfully deleted", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Poll deleted successfully\"}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not poll owner", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only poll owner can delete\"}")))
    })
    @DeleteMapping("/{pollId}")
    public ResponseEntity<?> deletePoll(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "Owner's email ID", required = true, example = "owner@example.com") @RequestParam String emailId) {

        try {
            pollService.deletePoll(pollId, emailId);
            return ResponseEntity.ok(Map.of("message", "Poll deleted successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete poll: " + e.getMessage()));
        }
    }

    @Operation(summary = "Assign Moderator", description = "Assigns a moderator to a poll with time-limited or permanent access. Moderators can edit polls and view results. Only the poll owner can assign moderators. Duration format: '2h' (hours), '3d' (days), '2w' (weeks), or 'forever'.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Moderator successfully assigned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Moderator assigned successfully\", \"moderatorEmail\": \"mod@campus.edu\", \"expiresAt\": \"2025-12-06T10:00:00\", \"isForeverAccess\": false}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not poll owner", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only owner can assign moderators\"}")))
    })
    @PostMapping("/{pollId}/moderators")
    public ResponseEntity<?> assignModerator(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "Owner's email ID", required = true, example = "owner@example.com") @RequestParam String emailId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Moderator assignment details", required = true, content = @Content(schema = @Schema(implementation = ModeratorAssignmentDTO.class), examples = @ExampleObject(value = "{\"moderatorEmail\": \"mod@campus.edu\", \"duration\": \"2w\"}"))) @RequestBody ModeratorAssignmentDTO moderatorDto) {

        try {
            PollModerator moderator = pollService.assignModerator(pollId, emailId, moderatorDto);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Moderator assigned successfully");
            response.put("moderatorEmail", moderator.getModeratorEmail());
            response.put("expiresAt", moderator.getExpiresAt());
            response.put("isForeverAccess", moderator.isForeverAccess());

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // remove a moderator from a poll
    @Operation(summary = "Remove Moderator", description = "Removes a moderator from a poll. Only the poll owner can remove moderators.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Moderator successfully removed", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"message\": \"Moderator removed successfully\"}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not poll owner", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only owner can remove moderators\"}")))
    })
    @DeleteMapping("/{pollId}/moderators/{moderatorEmail}")
    public ResponseEntity<?> removeModerator(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "Moderator's email ID to remove", required = true, example = "mod@campus.edu") @PathVariable String moderatorEmail,
            @Parameter(description = "Owner's email ID", required = true, example = "owner@example.com") @RequestParam String emailId) {

        try {
            pollService.removeModerator(pollId, emailId, moderatorEmail);
            return ResponseEntity.ok(Map.of("message", "Moderator removed successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to remove moderator: " + e.getMessage()));
        }
    }

    // get all moderators for a poll (owner only)
    @Operation(summary = "List Moderators", description = "Lists all moderators for a poll with their access details (assigned time, expiration, validity status). Only the poll owner can view moderators.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of moderators returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"moderators\": [{\"moderatorEmail\": \"mod@campus.edu\", \"assignedAt\": \"2025-11-07T10:00:00\", \"expiresAt\": \"2025-11-21T10:00:00\", \"isForeverAccess\": false, \"isCurrentlyValid\": true}]}"))),
            @ApiResponse(responseCode = "403", description = "Access denied - not poll owner", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Access denied: only owner can view moderators\"}")))
    })
    @GetMapping("/{pollId}/moderators")
    public ResponseEntity<?> getPollModerators(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "Owner's email ID", required = true, example = "owner@example.com") @RequestParam String emailId) {

        try {
            List<PollModerator> moderators = pollService.getPollModerators(pollId, emailId);

            List<Map<String, Object>> moderatorList = moderators.stream()
                    .map(mod -> {
                        Map<String, Object> modData = new HashMap<>();
                        modData.put("moderatorEmail", mod.getModeratorEmail());
                        modData.put("assignedAt", mod.getAssignedAt());
                        modData.put("expiresAt", mod.getExpiresAt());
                        modData.put("isForeverAccess", mod.isForeverAccess());
                        modData.put("isCurrentlyValid", mod.isCurrentlyValid());
                        return modData;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of("moderators", moderatorList));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get moderators: " + e.getMessage()));
        }
    }

    @Operation(summary = "Get User's Accessible Polls", description = "Lists all polls accessible to a user with their role (OWNER, MODERATOR, or MEMBER). Includes PUBLIC polls and PRIVATE polls where user has access. Shows moderator expiration details if applicable.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of accessible polls with roles", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"polls\": [{\"pollId\": 1, \"title\": \"Coffee Poll\", \"type\": \"YES_NO\", \"role\": \"OWNER\", \"visibility\": \"PUBLIC\", \"isActive\": true}, {\"pollId\": 4, \"title\": \"Fruit Ranking\", \"type\": \"RANKING\", \"role\": \"MODERATOR\", \"visibility\": \"PRIVATE\", \"moderatorExpiresAt\": \"2025-12-01T00:00:00\", \"isForeverAccess\": false}]}"))),
            @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to fetch accessible polls\"}")))
    })
    @GetMapping("/user/{emailId}/accessible")
    public ResponseEntity<?> getUserAccessiblePolls(
            @Parameter(description = "User's email ID", required = true, example = "user@example.com") @PathVariable String emailId) {
        try {
            List<Map<String, Object>> polls = pollService.getUserAccessiblePolls(emailId);
            return ResponseEntity.ok(Map.of("polls", polls));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to fetch accessible polls: " + e.getMessage()));
        }
    }

    // check a users access level for a poll
    @Operation(summary = "Check Access Level", description = "Checks a user's access level and permissions for a poll. Returns role (OWNER, MODERATOR, MEMBER, or NONE) and specific permissions (canEdit, canDelete, etc.).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Access level details returned", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"pollId\": 1, \"userEmail\": \"user@example.com\", \"role\": \"MODERATOR\", \"canEdit\": true, \"canDelete\": false, \"isOwner\": false, \"isModerator\": true}"))),
            @ApiResponse(responseCode = "500", description = "Server error", content = @Content(mediaType = "application/json", examples = @ExampleObject(value = "{\"error\": \"Failed to check access level\"}")))
    })
    @GetMapping("/{pollId}/access-level")
    public ResponseEntity<?> checkAccessLevel(
            @Parameter(description = "Poll ID", required = true, example = "1") @PathVariable Long pollId,
            @Parameter(description = "User's email ID", required = true, example = "user@example.com") @RequestParam String emailId) {

        try {
            boolean isOwner = pollService.isPollOwner(pollId, emailId);
            boolean isModerator = pollService.isPollModerator(pollId, emailId);
            boolean canEdit = pollService.canEditPoll(pollId, emailId);
            boolean canDelete = pollService.canDeletePoll(pollId, emailId);

            String role = isOwner ? "OWNER" : (isModerator ? "MODERATOR" : "USER");

            Map<String, Object> response = new HashMap<>();
            response.put("pollId", pollId);
            response.put("userEmail", emailId);
            response.put("role", role);
            response.put("canEdit", canEdit);
            response.put("canDelete", canDelete);
            response.put("isOwner", isOwner);
            response.put("isModerator", isModerator);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to check access level: " + e.getMessage()));
        }
    }

    // helper method for creatin polls to assign moderators from a list
    private void assignModeratorsFromList(Long pollId, String ownerEmail, List<ModeratorAssignmentDTO> moderators) {
        for (ModeratorAssignmentDTO dto : moderators) {
            try {
                pollService.assignModerator(pollId, ownerEmail, dto);
            } catch (Exception e) {
                System.err.println("Failed to assign moderator: " + dto.getModeratorEmail() + " → " + e.getMessage());
            }
        }
    }
}