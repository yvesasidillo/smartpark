package com.smartpark.lot;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartpark.support.AuthHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ParkingLotControllerIT {

    @Autowired MockMvc mvc;

    private ResultActions create(String id, int capacity) throws Exception {
        return mvc.perform(post("/api/lots").header("Authorization", AuthHelper.bearer(mvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lotId\":\"" + id + "\",\"location\":\"Main St\",\"capacity\":" + capacity
                        + ",\"costPerMinute\":0.50}"));
    }

    @Test
    void createLot_returns201() throws Exception {
        create("T4-create", 10).andExpect(status().isCreated())
                .andExpect(jsonPath("$.lotId").value("T4-CREATE"))
                .andExpect(jsonPath("$.occupiedSpaces").value(0))
                .andExpect(jsonPath("$.availableSpaces").value(10));
    }

    @Test
    void lotIdAndLocation_normalizedToUpperCase() throws Exception {
        mvc.perform(post("/api/lots").header("Authorization", AuthHelper.bearer(mvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lotId\":\"t9-lc-1\",\"location\":\"Quezon City\",\"capacity\":3,\"costPerMinute\":0.50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lotId").value("T9-LC-1"))
                .andExpect(jsonPath("$.location").value("QUEZON CITY"));
        mvc.perform(get("/api/lots/t9-lc-1").header("Authorization", AuthHelper.bearer(mvc)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/lots/t9-lc-1/availability").header("Authorization", AuthHelper.bearer(mvc)))
                .andExpect(status().isOk());
        create("T9-LC-1", 3).andExpect(status().isConflict());
    }

    @Test
    void createLot_idOver50Chars_returns400() throws Exception {
        create("T4-" + "x".repeat(48), 10).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.lotId").exists());
    }

    @Test
    void createLot_zeroCapacity_returns400() throws Exception {
        create("T4-zero", 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.capacity").exists());
    }

    @Test
    void createLot_duplicate_returns409() throws Exception {
        create("T4-dup", 5).andExpect(status().isCreated());
        create("T4-dup", 5).andExpect(status().isConflict());
    }

    @Test
    void availability_newLot_allFree() throws Exception {
        create("T4-avail", 7).andExpect(status().isCreated());
        mvc.perform(get("/api/lots/T4-avail/availability").header("Authorization", AuthHelper.bearer(mvc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(7))
                .andExpect(jsonPath("$.occupiedSpaces").value(0))
                .andExpect(jsonPath("$.availableSpaces").value(7));
    }

    @Test
    void getUnknownLot_returns404() throws Exception {
        mvc.perform(get("/api/lots/T4-nope").header("Authorization", AuthHelper.bearer(mvc)))
                .andExpect(status().isNotFound());
    }
}
