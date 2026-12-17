package io.github.feraskha99.jobspur;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:jobspur-tests")
class ApplicationApiTest {
    private static final String SAVED = """
            {"company":"  Nordlicht  ","title":"Java Developer","stage":"SAVED"}
            """;
    private static final String INTERVIEW = """
            {"company":"Nordlicht","title":"Java Developer","stage":"INTERVIEW",
             "appliedOn":"2026-03-05","interviewAt":"2026-03-09T14:30:00+01:00"}
            """;

    @LocalServerPort int port;
    @Autowired JdbcClient db;
    @Autowired JsonMapper json;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void clear() {
        db.sql("DELETE FROM applications").update();
    }

    private HttpRequest request(String method, String path, String body) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/applications" + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
    }

    private HttpResponse<String> send(String method, String path, String body, int expected) throws Exception {
        var reply = client.send(request(method, path, body), HttpResponse.BodyHandlers.ofString());
        assertThat(reply.statusCode()).as(reply.body()).isEqualTo(expected);
        return reply;
    }

    private String save(String body) throws Exception {
        var created = send("POST", "", body, 201);
        String id = json.readTree(created.body()).get("id").asString();
        assertThat(created.headers().firstValue("location")).contains("/api/applications/" + id);
        return "/" + id;
    }

    @Test
    void savedRoleCanBecomeAnInterviewAndThenBeRemoved() throws Exception {
        String path = save(SAVED);
        var saved = json.readTree(send("GET", path, "", 200).body());
        assertThat(saved.get("company").asString()).isEqualTo("Nordlicht");
        send("PUT", path + "?version=0", INTERVIEW, 200);
        var row = json.readTree(send("GET", "", "", 200).body()).get(0);
        assertThat(row.get("version").asLong()).isEqualTo(1);
        assertThat(row.get("interviewAt").asString()).isEqualTo("2026-03-09T13:30:00Z");
        send("DELETE", path + "?version=1", "", 204);
        send("GET", path, "", 404);
    }

    @Test
    void staleTabCannotOverwriteOrDeleteTheCurrentRevision() throws Exception {
        String path = save(SAVED);
        send("PUT", path + "?version=0", INTERVIEW, 200);
        send("PUT", path + "?version=0", SAVED, 409);
        send("DELETE", path + "?version=0", "", 409);
        assertThat(send("GET", path, "", 200).body()).contains("INTERVIEW");
    }

    @Test
    void twoRequestsForTheSameMinuteCannotBothWin() throws Exception {
        var first = client.sendAsync(request("POST", "", INTERVIEW), HttpResponse.BodyHandlers.ofString());
        String other = INTERVIEW.replace("Nordlicht", "Bergwerk").replace("14:30:00+01:00", "13:30:45Z");
        var second = client.sendAsync(request("POST", "", other), HttpResponse.BodyHandlers.ofString());
        assertThat(new int[]{first.get(10, TimeUnit.SECONDS).statusCode(),
                second.get(10, TimeUnit.SECONDS).statusCode()}).containsExactlyInAnyOrder(201, 409);
        assertThat(json.readTree(send("GET", "", "", 200).body()).size()).isEqualTo(1);
    }

    @Test
    void archivingFreesTheSlotAndAFailedEditRollsBack() throws Exception {
        String first = save(INTERVIEW);
        String second = save(SAVED);
        send("PUT", second + "?version=0", INTERVIEW, 409);
        assertThat(send("GET", second, "", 200).body()).contains("SAVED");
        send("PUT", first + "?version=0", SAVED.replace("SAVED", "CLOSED"), 200);
        send("PUT", second + "?version=0", INTERVIEW, 200);
    }

    @Test
    void invalidInputNeverCreatesARow() throws Exception {
        send("POST", "", SAVED.replace("Nordlicht", " "), 400);
        send("POST", "", SAVED.replace("SAVED", "APPLIED"), 400);
        send("POST", "", SAVED.replace("SAVED", "INTERVIEW"), 400);
        send("POST", "", INTERVIEW.replace("INTERVIEW", "OFFER"), 400);
        send("POST", "", SAVED.replace("{", "{\"url\":\"javascript:alert(1)\","), 400);
        assertThat(send("GET", "", "", 200).body()).isEqualTo("[]");
    }
}
