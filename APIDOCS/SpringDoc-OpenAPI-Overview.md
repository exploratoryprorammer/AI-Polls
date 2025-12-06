**SpringDoc OpenAPI Overview**

This document explains how to use SpringDoc to automatically generate OpenAPI 3 documentation for Spring Boot 3.x REST APIs (with integrated Swagger UI) and applies the guidance to the `onetoone` project in this workspace. Use the existing APIDOCS text files for endpoint-level details — links are provided in the "Project API Mapping" section.

**Setup**

- **Dependency (Maven)**: add the starter UI dependency to your `pom.xml` to enable auto-generated OpenAPI specs and Swagger UI.

```
<dependency>
  <groupId>org.springdoc</groupId>
  <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
  <version>2.8.5</version>
</dependency>
```

- **Access endpoints**: after starting the Spring Boot app you will have:
  - OpenAPI JSON/YAML: `GET /v3/api-docs`
  - Swagger UI: `/swagger-ui/index.html`

**Configuration (application.properties or application.yml)**

- Example properties to customize paths and behavior:

```
springdoc.api-docs.path=/v3/api-docs
springdoc.swagger-ui.path=/swagger-ui/index.html
springdoc.packages-to-scan=onetoone
springdoc.model-and-view-allowed=true
```

You can also configure multiple groups, the default title, descriptions, or disable indexing for certain packages.

**Organization: Tags and Grouping**

- Use `@Tag` on controllers or on controller-level `@Operation` to group endpoints.
- Example:

```
@Tag(name = "Live Discussion", description = "Discussion endpoints")
@RestController
@RequestMapping("/api/discussions")
public class DiscussionController {

  @Operation(summary = "Create discussion", description = "Creates new discussion")
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "Created"),
    @ApiResponse(responseCode = "400", description = "Bad Request")
  })
  @PostMapping
  public ResponseEntity<DiscussionResponse> createDiscussion(@RequestBody @Valid CreateDiscussionRequest req) { ... }

}
```

Use `@Tag` names that match functional areas (e.g., `Users`, `Polling`, `Polling Window`, `Live Results`, `AI / Chat`). SpringDoc will render these groups in Swagger UI.

**Automatic documentation features**

- SpringDoc automatically generates schema information from JSR-303 validation annotations on DTOs and request bodies (`@NotNull`, `@Size`, `@Email`, etc.). Ensure DTO fields are annotated with validation constraints and annotated `@RequestBody` parameters are marked `@Valid` to have these constraints appear in the spec.
- HTTP response codes are detected from controller `@ResponseStatus` or inferred from `ResponseEntity` return types and `@ApiResponses`/`@ApiResponse` annotations when more control is needed.

**Enhanced documentation (OpenAPI annotations)**

- Use the following annotations for richer docs:
  - `@Operation(summary = ..., description = ...)`
  - `@ApiResponses({@ApiResponse(responseCode = "200", description = "OK", content = @Content(...))})`
  - `@Parameter`, `@RequestBody(description = "...", required = true)`
  - `@Schema(description = "...", example = "...")` on DTO fields when you need explicit examples or richer descriptions.

Example combining validation and OpenAPI:

```
public class CreateDiscussionRequest {
  @NotBlank
  @Size(max = 200)
  @Schema(description = "Title of discussion", example = "Campus Town Hall")
  private String title;

  @Schema(description = "Optional description")
  private String description;
}
```

When this DTO is used in a controller method with `@RequestBody @Valid`, SpringDoc shows the field constraints automatically.

**Additional features**

- WebFlux support: use the `springdoc-openapi-starter-webflux-ui` artifact for reactive applications.
- Maven plugin: SpringDoc provides a Maven plugin to generate OpenAPI files at build time if you need static artifacts.
- Spring Data pagination: SpringDoc has built-in support to document pagination using `Pageable` and page responses.
- Kotlin compatibility: SpringDoc works with Kotlin projects with minor adaptations (use `kotlin-spring` plugin for nullability hints).

**Project API Mapping (onetoone project)**
The `onetoone` module contains the controllers and services that expose REST endpoints. Use the APIDOCS text files in this repository for endpoint-level details and payloads. Below are recommended tags, base paths and annotation suggestions per controller. Where detailed endpoint descriptions exist, they are already captured inside the `APIDOCS/` text files — follow those files when writing `@Operation` summaries and examples.

- **Live Discussion**

  - Controller: `onetoone.LiveDiscussion.controller.DiscussionController`
  - Suggested Tag: `Live Discussion`
  - Suggested base path: `/api/discussions` (or keep existing mapping in code)
  - APIDOCS source: `APIDOCS/LiveDiscussiondocs.txt`

- **Live Results**

  - Controller: `onetoone.LiveResults.controller.LiveResultsController`
  - Suggested Tag: `Live Results`
  - APIDOCS source: `APIDOCS/LiveResultsdocs.txt`

- **Polling**

  - Controller: `onetoone.Polling.controller.PollController`
  - Suggested Tag: `Polling`
  - APIDOCS source: `APIDOCS/pollapidocs.txt`

- **Polling Window / Groups**

  - Controllers: `onetoone.PollingWindow.controller.PollingWindowController`, `GroupController`
  - Suggested Tag: `Polling Window` and `Groups`
  - APIDOCS source: `APIDOCS/PollingWindowdocs.txt`

- **Location / Voting Eligibility**

  - Controller: `onetoone.Location.controller.LocationController`
  - Suggested Tag: `Location`
  - APIDOCS source: (see `APIDOCS/LiveResultsdocs.txt` and project `Location` DTOs for examples)

- **Users / Authentication**

  - Controller: `onetoone.Users.controller.UserController`
  - Suggested Tag: `Users`
  - APIDOCS source: `APIDOCS/usersapidocs.txt`

- **AI / Chat**
  - Controller: `onetoone.AI.controller.ChatController`
  - Suggested Tag: `AI / Chat`
  - APIDOCS source: `APIDOCS/RAGChatbot.txt` and relevant chat docs

Notes on mapping:

- For each controller, add a `@Tag` annotation at the class level and add `@Operation` on each public endpoint with a concise summary and a reference to the APIDOCS text where request/response shapes are detailed.
- Use `@Schema` on DTO fields when the APIDOCS files include example values or non-obvious constraints.

**Example changes to make in code (suggested edits)**

1. Add `@Tag` on top of controller classes:

```
@Tag(name = "Polling", description = "Create, manage and vote on polls")
@RestController
@RequestMapping("/api/polls")
public class PollController { ... }
```

2. Annotate endpoints with `@Operation` and add `@ApiResponses` for clarity:

```
@Operation(summary = "Submit vote", description = "Submits a vote for a given poll")
@ApiResponses({
  @ApiResponse(responseCode = "200", description = "Vote accepted"),
  @ApiResponse(responseCode = "404", description = "Poll not found")
})
@PostMapping("/{pollId}/vote")
public ResponseEntity<Void> vote(@PathVariable Long pollId, @RequestBody @Valid VoteRequest req) { ... }
```

3. Ensure DTOs contain JSR-303 annotations, e.g. `@NotNull`, `@Size`, and optionally `@Schema` with examples.

**Where the project documentation lives**

- APIDOCS folder (this repo):
  - `APIDOCS/LiveDiscussiondocs.txt` — discussion endpoints
  - `APIDOCS/LiveResultsdocs.txt` — live results endpoints
  - `APIDOCS/pollapidocs.txt` — polling endpoints and payloads
  - `APIDOCS/PollingWindowdocs.txt` — polling window and group flows
  - `APIDOCS/RAGChatbot.txt` — AI/chat related endpoints
  - `APIDOCS/usersapidocs.txt` — users + auth

Reference these files when filling `@Operation` descriptions and examples to keep the OpenAPI docs consistent with your existing textual API specs.

**Verification / Quick checks**

- After adding the dependency and annotating controllers, run the application and visit `http://localhost:8080/swagger-ui/index.html` to visually inspect your API.
- The raw OpenAPI JSON is at `http://localhost:8080/v3/api-docs`. You can download it or feed it into generator tools.

**Optional: Generate static OpenAPI files at build time**

- Add and configure the `springdoc-openapi-maven-plugin` (or a custom build plugin) to emit an OpenAPI JSON/YAML during `mvn package` for CI or documentation sites.

**Next steps I can take for you**

- Add the `springdoc-openapi-starter-webmvc-ui` dependency to `springboot_example/pom.xml` and commit the change.
- Insert example `@Tag` and `@Operation` annotations in a couple of controllers (e.g., `DiscussionController`, `PollController`) as a PR-ready patch.
- Run the project and confirm Swagger UI is available.

If you want, I can apply the dependency change and add sample annotations to one or two controllers now; tell me which controllers to start with.

---

File created: `APIDOCS/SpringDoc-OpenAPI-Overview.md`
