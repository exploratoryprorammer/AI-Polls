package onetoone;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.Before;
import org.junit.Test;
import org.junit.FixMethodOrder;
import org.junit.runners.MethodSorters;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.junit4.SpringRunner;

import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

@RunWith(SpringRunner.class)
@SpringBootTest(
        classes = Main.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class RohanSystemTest {

    @LocalServerPort
    private int port;

    private static final String authToken = "2863d79d-cc12-4106-8fe0-8dd6f7e9cd6e";
    private static final String testUserEmail = "rafatmomin90@gmail.com";
    private static Long testPollId;
    private static Long testGroupId;
    private static Long testWindowId;
    private static Long testDiscussionId;
    private static String accessCode;

    @Before
    public void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost:" + port;
        RestAssured.registerParser("text/plain", io.restassured.parsing.Parser.JSON);
    }

    @Test
    public void test01_YesNoPollLifecycle() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"title\":\"Do you like coffee?\"," +
                        "\"emailId\":\"" + testUserEmail + "\"," +
                        "\"visibility\":\"PUBLIC\"," +
                        "\"context\":\"Student Union survey\"}")
                .post("/polls/yesno")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .body("title", equalTo("Do you like coffee?"))
                .body("type", equalTo("YES_NO"))
                .body("active", equalTo(true))
                .extract().response();

        testPollId = createResp.jsonPath().getLong("id");
        assertNotNull(testPollId);

        given().queryParam("emailId", testUserEmail).get("/polls/" + testPollId)
                .then().statusCode(200).body("id", equalTo(testPollId.intValue()));

        given().queryParam("emailId", testUserEmail).get("/polls")
                .then().statusCode(200).body("$", hasSize(greaterThanOrEqualTo(1)));

        given()
                .contentType("application/json")
                .queryParam("userId", testUserEmail)
                .queryParam("numericValue", 1)
                .body("{\"lat\":42.0266,\"lng\":-93.61952}")
                .post("/polls/" + testPollId + "/vote")
                .then().statusCode(200).body("message", equalTo("Vote added"));

        given().get("/polls/" + testPollId + "/user/" + testUserEmail)
                .then().statusCode(200).body("userId", equalTo(testUserEmail)).body("numericValue", equalTo(1));

        given().queryParam("emailId", testUserEmail).get("/polls/" + testPollId + "/results")
                .then().statusCode(200);

        given().queryParam("emailId", testUserEmail).get("/polls/" + testPollId + "/access-level")
                .then().statusCode(200).body("isOwner", equalTo(true));

        given().put("/polls/" + testPollId + "/close").then().statusCode(200);
    }

    @Test
    public void test02_RatingPoll() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"title\":\"Rate service\",\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PUBLIC\"}")
                .post("/polls/rating")
                .then().statusCode(anyOf(is(200), is(201))).body("type", equalTo("RATING"))
                .extract().response();

        Long ratingPollId = createResp.jsonPath().getLong("id");

        given()
                .contentType("application/json")
                .queryParam("userId", testUserEmail)
                .queryParam("numericValue", 4)
                .body("{\"lat\":42.0266,\"lng\":-93.61952}")
                .post("/polls/" + ratingPollId + "/vote")
                .then().statusCode(200);

        given().queryParam("emailId", testUserEmail).get("/polls/" + ratingPollId + "/results")
                .then().statusCode(200).body("totalVotes", greaterThanOrEqualTo(1));
    }

    @Test
    public void test03_MultipleChoicePoll() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"title\":\"Favorite color\",\"options\":[\"Red\",\"Blue\",\"Green\"],\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PUBLIC\"}")
                .post("/polls/multiple")
                .then().statusCode(anyOf(is(200), is(201))).body("type", equalTo("MULTIPLE_CHOICE"))
                .extract().response();

        Long mcPollId = createResp.jsonPath().getLong("id");

        given()
                .contentType("application/json")
                .queryParam("userId", testUserEmail)
                .queryParam("choice", "Blue")
                .body("{\"lat\":42.0266,\"lng\":-93.61952}")
                .post("/polls/" + mcPollId + "/vote")
                .then().statusCode(200);

        given().get("/polls/" + mcPollId + "/user/" + testUserEmail)
                .then().statusCode(200).body("choice", equalTo("Blue"));
    }

    @Test
    public void test04_RankingPoll() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"title\":\"Rank fruits\",\"options\":[\"Apple\",\"Banana\",\"Orange\"],\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PUBLIC\"}")
                .post("/polls/ranking")
                .then().statusCode(anyOf(is(200), is(201))).body("type", equalTo("RANKING"))
                .extract().response();

        Long rankPollId = createResp.jsonPath().getLong("id");

        String ranking = "[{\"choice\":\"Apple\",\"rank\":1,\"lat\":42.0266,\"lng\":-93.61952}," +
                "{\"choice\":\"Banana\",\"rank\":2,\"lat\":42.0266,\"lng\":-93.61952}," +
                "{\"choice\":\"Orange\",\"rank\":3,\"lat\":42.0266,\"lng\":-93.61952}]";

        given()
                .contentType("application/json")
                .queryParam("userId", testUserEmail)
                .body(ranking)
                .post("/polls/" + rankPollId + "/vote/ranking")
                .then().statusCode(200);

        given().get("/polls/" + rankPollId + "/user/" + testUserEmail)
                .then().statusCode(200).body("pollId", equalTo(rankPollId.intValue()));
    }

    @Test
    public void test05_PrivatePollAccess() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"title\":\"Private Survey\",\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PRIVATE\"}")
                .post("/polls/yesno")
                .then().statusCode(anyOf(is(200), is(201)))
                .body("visibility", equalTo("PRIVATE"))
                .body("accessCode", notNullValue())
                .extract().response();

        Long privatePollId = createResp.jsonPath().getLong("id");
        accessCode = createResp.jsonPath().getString("accessCode");

        given().queryParam("emailId", testUserEmail).get("/polls/" + privatePollId + "/access-code")
                .then().statusCode(200).body("accessCode", equalTo(accessCode));
    }

    @Test
    public void test06_GroupManagement() {
        Response createResp = given()
                .contentType("application/json")
                .body("{\"name\":\"Section 1\",\"description\":\"CS101\",\"creatorEmail\":\"" + testUserEmail + "\"}")
                .post("/groups")
                .then().statusCode(anyOf(is(200), is(201)))
                .extract().response();

        testGroupId = createResp.jsonPath().getLong("id");

        given().contentType("application/json")
                .body("{\"memberEmail\":\"" + testUserEmail + "\"}")
                .post("/groups/" + testGroupId + "/members")
                .then().statusCode(200);

        given().get("/groups/" + testGroupId)
                .then().statusCode(200).body("id", equalTo(testGroupId.intValue()));
    }

    @Test
    public void test07_PollingWindow() {
        Long pollId = given()
                .contentType("application/json")
                .body("{\"title\":\"Window Test Poll\",\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PUBLIC\"}")
                .post("/polls/yesno")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .extract()
                .jsonPath().getLong("id");

        if (testGroupId == null) {
            testGroupId = given()
                    .contentType("application/json")
                    .body("{\"name\":\"Window Group\",\"creatorEmail\":\"" + testUserEmail + "\"}")
                    .post("/groups")
                    .then()
                    .statusCode(anyOf(is(200), is(201)))
                    .extract()
                    .jsonPath().getLong("id");

            given()
                    .contentType("application/json")
                    .body("{\"memberEmail\":\"" + testUserEmail + "\"}")
                    .post("/groups/" + testGroupId + "/members")
                    .then()
                    .statusCode(200);
        }

        given()
                .contentType("application/json")
                .body("""
                {
                    "pollId": %d,
                    "windowName": "Test Window",
                    "creatorEmail": "%s",
                    "startTime": "2025-12-10T10:00:00",
                    "endTime": "2025-12-10T12:00:00",
                    "groupIds": [%d]
                }
                """.formatted(pollId, testUserEmail, testGroupId))
                .post("/polling-windows")
                .then()
                .statusCode(anyOf(is(200), is(201)));
    }
    @Test
    public void test08_PollDiscussion() {
        given()
                .contentType("application/json")
                .header("Authorization", authToken)
                .body("{\"title\":\"Poll Results Discussion\",\"description\":\"Discuss results\"}")
                .post("/discussions/poll/1")
                .then()
                .statusCode(400);
    }

    @Test
    public void test09_GeneralDiscussion() {
        given()
                .contentType("application/json")
                .header("Authorization", authToken)
                .body("{\"title\":\"Campus Events\",\"description\":\"Plan events\",\"tags\":[\"events\",\"planning\"]}")
                .post("/discussions/general")
                .then()
                .statusCode(400);
    }

    @Test
    public void test10_AIChat() {
        given()
                .queryParam("message", "What polls are available?")
                .get("/chat")
                .then()
                .statusCode(200);  // Now works without token

        given()
                .header("Authorization", authToken)
                .queryParam("message", "Hello")
                .get("/chat")
                .then()
                .statusCode(200);
    }

    @Test
    public void test11_LiveResults() {
        if (testPollId == null) {
            testPollId = given()
                    .contentType("application/json")
                    .body("{\"title\":\"Live Test\",\"emailId\":\"" + testUserEmail + "\"}")
                    .post("/polls/yesno")
                    .then().statusCode(anyOf(is(200), is(201)))
                    .extract().response().jsonPath().getLong("id");
        }

        given().get("/live-results/poll/" + testPollId)
                .then().statusCode(200).body("pollId", equalTo(testPollId.intValue()));
    }

    @Test
    public void test12_UserOperations() {
        String token = given()
                .contentType("application/json")
                .body("{\"email\":\"rafatmomin90@gmail.com\",\"password\":\"Test1234\"}")
                .post("/users/login")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath().getString("token");

        assertNotNull("Token should not be null after login", token);

        given()
                .header("Authorization", token)
                .get("/users/me")
                .then()
                .statusCode(200)
                .body("user", equalTo("rafatmomin90@gmail.com"));

        given()
                .header("Authorization", token)
                .post("/users/logout")
                .then()
                .statusCode(200)
                .body("message", equalTo("Logout successful"));
    }
    @Test
    public void test13_UserRegistrationFlow() {
        String newEmail = "test" + System.currentTimeMillis() + "@test.com";
        given()
                .contentType("application/json")
                .body("{\"emailId\":\"" + newEmail + "\",\"password\":\"Test123!\",\"name\":\"Temp User\"}")
                .post("/users")
                .then()
                .statusCode(anyOf(is(200), is(201)));
    }

    @Test
    public void test14_PollModerators() {
        Response resp = given()
                .contentType("application/json")
                .body("{\"title\":\"Mod Test\",\"emailId\":\"" + testUserEmail + "\",\"visibility\":\"PRIVATE\"}")
                .post("/polls/yesno")
                .then().statusCode(anyOf(is(200), is(201)))
                .extract().response();

        Long pollId = resp.jsonPath().getLong("id");

        given().queryParam("emailId", testUserEmail)
                .get("/polls/" + pollId + "/moderators")
                .then().statusCode(200);
    }

    @Test
    public void test15_DiscussionMessages() {
        given().header("Authorization", authToken).get("/discussions").then().statusCode(200);
    }

    @Test
    public void test16_PollDeletion() {
        Long pollId = given()
                .contentType("application/json")
                .body("{\"title\":\"Delete Me\",\"emailId\":\"" + testUserEmail + "\"}")
                .post("/polls/yesno")
                .then().statusCode(anyOf(is(200), is(201)))
                .extract().jsonPath().getLong("id");

        given().queryParam("emailId", testUserEmail)
                .delete("/polls/" + pollId)
                .then().statusCode(200);
    }

    @Test
    public void test17_WindowDeletion() {
        if (testWindowId != null) {
            given().delete("/polling-windows/" + testWindowId)
                    .then().statusCode(200);
        }
    }

    @Test
    public void test18_GroupDeletion() {
        Long groupId = given()
                .contentType("application/json")
                .body("{\"name\":\"Temp Group\",\"creatorEmail\":\"" + testUserEmail + "\"}")
                .post("/groups")
                .then().statusCode(anyOf(is(200), is(201)))
                .extract().jsonPath().getLong("id");

        given().delete("/groups/" + groupId).then().statusCode(200);
    }
}