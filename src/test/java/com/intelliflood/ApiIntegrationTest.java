package com.intelliflood;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    private static final String ADMIN_KEY = "test-admin-key-1234";

    @Test
    void healthAndErrorCodesAndFullFlow() throws Exception {
        // 200 Health
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.database").value("ok"));

        // 401 Admin without key
        mvc.perform(get("/api/v1/authorities/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 404 Not found
        mvc.perform(get("/api/v1/points/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 201 Create zone
        String zoneRes = mvc.perform(post("/api/v1/admin/zones")
                        .header("X-Admin-Key", ADMIN_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Riviera\",\"commune\":\"Cocody\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long zoneId = mapper.readTree(zoneRes).get("id").asLong();

        // 201 Create point
        String pointRes = mvc.perform(post("/api/v1/admin/points")
                        .header("X-Admin-Key", ADMIN_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"COC-100\",\"name\":\"Canal Test\",\"zone_id\":" + zoneId +
                                ",\"latitude\":5.35,\"longitude\":-3.96,\"canal_depth_cm\":100,\"sensor_height_cm\":120}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.api_key").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String apiKey = mapper.readTree(pointRes).get("api_key").asText();

        // 409 Conflict duplicate point code
        mvc.perform(post("/api/v1/admin/points")
                        .header("X-Admin-Key", ADMIN_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"COC-100\",\"name\":\"Dup\",\"zone_id\":" + zoneId +
                                ",\"latitude\":5.35,\"longitude\":-3.96,\"canal_depth_cm\":100,\"sensor_height_cm\":120}"))
                .andExpect(status().isConflict());

        // 401 Sensor without key
        mvc.perform(post("/api/v1/measurements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"point_code\":\"COC-100\",\"distance_cm\":30}"))
                .andExpect(status().isUnauthorized());

        // 201 Sensor measurement triggering RED alert (height = 90cm = 90% > 80%)
        String ingestRes = mvc.perform(post("/api/v1/measurements")
                        .header("X-API-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"point_code\":\"COC-100\",\"distance_cm\":30}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alert_level").value("rouge"))
                .andExpect(jsonPath("$.alert_id").isNumber())
                .andReturn().getResponse().getContentAsString();
        JsonNode ingestNode = mapper.readTree(ingestRes);
        assert ingestNode.get("state_updated").asBoolean();

        // 400 Validation error
        mvc.perform(post("/api/v1/subscriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"\",\"zone_id\":" + zoneId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 200 Pagination on /zones, /points, /alerts
        mvc.perform(get("/api/v1/zones?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.total_elements").isNumber());

        mvc.perform(get("/api/v1/alerts?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].level").value("rouge"))
                .andExpect(jsonPath("$.total_elements").value(1));
    }
}
