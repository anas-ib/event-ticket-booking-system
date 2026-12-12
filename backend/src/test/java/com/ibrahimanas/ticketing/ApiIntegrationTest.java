package com.ibrahimanas.ticketing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibrahimanas.ticketing.auth.Role;
import com.ibrahimanas.ticketing.auth.UserAccount;
import com.ibrahimanas.ticketing.auth.UserRepository;
import com.ibrahimanas.ticketing.common.AbstractIntegrationTest;
import com.ibrahimanas.ticketing.event.EventRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Full API flow against a real PostgreSQL (Testcontainers in CI, local DB via
 * TEST_DB_URL): auth, admin event management, search, booking and cancellation.
 */
@AutoConfigureMockMvc
class ApiIntegrationTest extends AbstractIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired EventRepository events;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cleanAndSeedAdmin() {
        jdbc.execute("DELETE FROM bookings");
        jdbc.execute("DELETE FROM events");
        jdbc.execute("DELETE FROM users");
        users.save(new UserAccount("Admin", "admin@example.com",
                encoder.encode("Admin@12345"), Role.ADMIN, Instant.now()));
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String registerAndLogin() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ibrahim\",\"email\":\"anas@example.com\","
                                + "\"password\":\"password123\"}"))
                .andExpect(status().isCreated());
        return login("anas@example.com", "password123");
    }

    private long createEvent(String adminToken, String code, Instant startsAt,
                             String price, int seats) throws Exception {
        MvcResult result = mvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"Java Conf " + code + "\","
                                + "\"venue\":\"Mumbai Hall\",\"category\":\"conference\","
                                + "\"startsAt\":\"" + startsAt + "\",\"ticketPrice\":" + price
                                + ",\"seatsAvailable\":" + seats + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void fullBookingFlow() throws Exception {
        String admin = login("admin@example.com", "Admin@12345");
        String user = registerAndLogin();
        Instant future = Instant.now().plus(7, ChronoUnit.DAYS);
        long eventId = createEvent(admin, "CONF-1", future, "499.00", 10);

        // duplicate code in another case is rejected by service + DB constraint
        mvc.perform(post("/api/events").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"conf-1\",\"name\":\"Copy\",\"venue\":\"Hall\","
                                + "\"category\":\"conference\",\"startsAt\":\"" + future + "\","
                                + "\"ticketPrice\":100,\"seatsAvailable\":5}"))
                .andExpect(status().isConflict());

        // non-admin cannot create events
        mvc.perform(post("/api/events").header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X-1\",\"name\":\"Nope\",\"venue\":\"Hall\","
                                + "\"category\":\"concert\",\"startsAt\":\"" + future + "\","
                                + "\"ticketPrice\":100,\"seatsAvailable\":5}"))
                .andExpect(status().isForbidden());

        // invalid ticket counts leave seats unchanged
        for (String body : new String[]{"{\"tickets\":0}", "{\"tickets\":1.5}",
                "{\"tickets\":\"2\"}", "{\"tickets\":null}"}) {
            mvc.perform(post("/api/events/" + eventId + "/book")
                            .header("Authorization", "Bearer " + user)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(events.findById(eventId).orElseThrow().getSeatsAvailable()).isEqualTo(10);

        // successful booking decrements seats and stores total price
        MvcResult booked = mvc.perform(post("/api/events/" + eventId + "/book")
                        .header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(1497.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();
        long bookingId = json.readTree(booked.getResponse().getContentAsString()).get("id").asLong();
        assertThat(events.findById(eventId).orElseThrow().getSeatsAvailable()).isEqualTo(7);

        // my bookings shows it; cancel restores seats; second cancel is 409
        mvc.perform(get("/api/bookings/me").header("Authorization", "Bearer " + user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookingId));
        mvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(events.findById(eventId).orElseThrow().getSeatsAvailable()).isEqualTo(10);
        mvc.perform(post("/api/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + user))
                .andExpect(status().isConflict());
    }

    @Test
    void searchFiltersCombineAndExcludePastEvents() throws Exception {
        String admin = login("admin@example.com", "Admin@12345");
        String user = registerAndLogin();
        Instant future = Instant.now().plus(7, ChronoUnit.DAYS);
        createEvent(admin, "CONF-1", future, "499.00", 10);
        createEvent(admin, "CONF-2", future.plus(30, ChronoUnit.DAYS), "1999.00", 10);
        createEvent(admin, "PAST-1", Instant.now().minus(1, ChronoUnit.DAYS), "499.00", 10);

        // list shows upcoming only
        MvcResult list = mvc.perform(get("/api/events").header("Authorization", "Bearer " + user))
                .andExpect(status().isOk()).andReturn();
        JsonNode listed = json.readTree(list.getResponse().getContentAsString());
        assertThat(listed.size()).isEqualTo(2);

        // combined filters with inclusive price boundary
        MvcResult search = mvc.perform(get("/api/events/search")
                        .param("name", "java").param("venue", "mumbai")
                        .param("category", "conference")
                        .param("minPrice", "499").param("maxPrice", "499")
                        .header("Authorization", "Bearer " + user))
                .andExpect(status().isOk()).andReturn();
        JsonNode found = json.readTree(search.getResponse().getContentAsString());
        assertThat(found.size()).isEqualTo(1);
        assertThat(found.get(0).get("code").asText()).isEqualTo("CONF-1");

        // inverted range is a clear 400
        mvc.perform(get("/api/events/search").param("minPrice", "1000").param("maxPrice", "100")
                        .header("Authorization", "Bearer " + user))
                .andExpect(status().isBadRequest());
    }

    @Test
    void authFailuresAndTamperedToken() throws Exception {
        registerAndLogin();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Copy\",\"email\":\"ANAS@example.com\","
                                + "\"password\":\"password123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"anas@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events").header("Authorization", "Bearer tampered.token.value"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocumentIsAvailable() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/events/search']").exists());
    }
}
