package com.smartpark.parking;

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
class ParkingFlowIT {

    @Autowired MockMvc mvc;

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).header("Authorization", AuthHelper.bearer(mvc))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions getJson(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", AuthHelper.bearer(mvc)));
    }

    private void lot(String id, int capacity) throws Exception {
        postJson("/api/lots", "{\"lotId\":\"" + id + "\",\"location\":\"Main St\",\"capacity\":" + capacity
                + ",\"costPerMinute\":0.50}").andExpect(status().isCreated());
    }

    private void vehicle(String plate) throws Exception {
        postJson("/api/vehicles", "{\"licensePlate\":\"" + plate + "\",\"type\":\"CAR\",\"ownerName\":\"Ann Lee\"}")
                .andExpect(status().isCreated());
    }

    private ResultActions checkIn(String plate, String lotId) throws Exception {
        return postJson("/api/parking/check-in", "{\"licensePlate\":\"" + plate + "\",\"lotId\":\"" + lotId + "\"}");
    }

    private ResultActions checkOut(String plate) throws Exception {
        return postJson("/api/parking/check-out", "{\"licensePlate\":\"" + plate + "\"}");
    }

    @Test
    void lowercaseLotId_checkInAndListWork() throws Exception {
        lot("T9-FL-1", 2);
        vehicle("T9-FL-C1");
        checkIn("T9-FL-C1", "t9-fl-1").andExpect(status().isCreated())
                .andExpect(jsonPath("$.lotId").value("T9-FL-1"));
        getJson("/api/lots/t9-fl-1/vehicles").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].licensePlate").value("T9-FL-C1"));
    }

    @Test
    void fullFlow() throws Exception {
        lot("T6-FLOW", 1);
        lot("T6-FLOW2", 5);
        vehicle("T6-F-1");
        vehicle("T6-F-2");

        checkIn("T6-F-1", "T6-FLOW").andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").isNumber())
                .andExpect(jsonPath("$.licensePlate").value("T6-F-1"))
                .andExpect(jsonPath("$.lotId").value("T6-FLOW"))
                .andExpect(jsonPath("$.checkInTime").exists())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        getJson("/api/lots/T6-FLOW/availability")
                .andExpect(jsonPath("$.occupiedSpaces").value(1))
                .andExpect(jsonPath("$.availableSpaces").value(0));

        getJson("/api/lots/T6-FLOW/vehicles").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].licensePlate").value("T6-F-1"))
                .andExpect(jsonPath("$[0].type").value("CAR"))
                .andExpect(jsonPath("$[0].ownerName").value("ANN LEE"))
                .andExpect(jsonPath("$[0].checkInTime").exists());

        checkIn("T6-F-2", "T6-FLOW").andExpect(status().isConflict());
        checkIn("T6-F-1", "T6-FLOW2").andExpect(status().isConflict());

        checkOut("T6-F-1").andExpect(status().isOk())
                .andExpect(jsonPath("$.lotId").value("T6-FLOW"))
                .andExpect(jsonPath("$.checkOutTime").exists())
                .andExpect(jsonPath("$.minutesParked").value(1))
                .andExpect(jsonPath("$.costPerMinute").value(0.5))
                .andExpect(jsonPath("$.cost").exists())
                .andExpect(jsonPath("$.status").value("CHECKED_OUT"));

        getJson("/api/lots/T6-FLOW/availability")
                .andExpect(jsonPath("$.occupiedSpaces").value(0))
                .andExpect(jsonPath("$.availableSpaces").value(1));
        getJson("/api/lots/T6-FLOW/vehicles").andExpect(jsonPath("$.length()").value(0));
        checkOut("T6-F-1").andExpect(status().isConflict());
    }

    @Test
    void checkIn_lowercasePlate_works() throws Exception {
        lot("T6-LC", 2);
        vehicle("T6-LC-1");
        checkIn("t6-lc-1", "T6-LC").andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate").value("T6-LC-1"));
        checkOut("t6-lc-1").andExpect(status().isOk());
    }

    @Test
    void checkIn_unknownVehicle_returns404() throws Exception {
        lot("T6-UNK", 2);
        checkIn("T6-NOPE", "T6-UNK").andExpect(status().isNotFound());
    }

    @Test
    void checkIn_unknownLot_returns404() throws Exception {
        vehicle("T6-NL-1");
        checkIn("T6-NL-1", "T6-NO-LOT").andExpect(status().isNotFound());
    }

    @Test
    void checkIn_blankFields_returns400() throws Exception {
        postJson("/api/parking/check-in", "{\"licensePlate\":\"\",\"lotId\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.licensePlate").exists())
                .andExpect(jsonPath("$.details.lotId").exists());
    }

    @Test
    void checkOut_unknownVehicle_returns404() throws Exception {
        checkOut("T6-NOPE-2").andExpect(status().isNotFound());
    }

    @Test
    void vehicles_unknownLot_returns404() throws Exception {
        getJson("/api/lots/T6-NO-LOT-2/vehicles").andExpect(status().isNotFound());
    }
}
