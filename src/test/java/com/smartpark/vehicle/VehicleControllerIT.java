package com.smartpark.vehicle;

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
class VehicleControllerIT {

    @Autowired MockMvc mvc;

    private ResultActions create(String plate, String type, String owner) throws Exception {
        return mvc.perform(post("/api/vehicles").header("Authorization", AuthHelper.bearer(mvc))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"licensePlate\":\"" + plate + "\",\"type\":\"" + type
                        + "\",\"ownerName\":\"" + owner + "\"}"));
    }

    @Test
    void register_returns201_plateUppercased() throws Exception {
        create("t5-abc-12", "CAR", "John Doe").andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate").value("T5-ABC-12"))
                .andExpect(jsonPath("$.type").value("CAR"))
                .andExpect(jsonPath("$.ownerName").value("JOHN DOE"));
    }

    @Test
    void register_ownerNameUppercased() throws Exception {
        create("T9-OWN-1", "CAR", "Juan Cruz").andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerName").value("JUAN CRUZ"));
    }

    @Test
    void register_plateWithSpace_returns400() throws Exception {
        create("T5 sp", "CAR", "John").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.licensePlate").exists());
    }

    @Test
    void register_plateWithUnderscore_returns400() throws Exception {
        create("T5_us", "CAR", "John").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.licensePlate").exists());
    }

    @Test
    void register_ownerWithDigit_returns400() throws Exception {
        create("T5-digit", "CAR", "John2").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.ownerName").exists());
    }

    @Test
    void register_unknownType_returns400() throws Exception {
        create("T5-bus", "BUS", "John").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_lowercaseType_accepted() throws Exception {
        create("T5-lower", "car", "John").andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CAR"));
    }

    @Test
    void register_duplicateDifferentCase_returns409() throws Exception {
        create("t5-dup", "CAR", "John").andExpect(status().isCreated());
        create("T5-DUP", "CAR", "John").andExpect(status().isConflict());
    }

    @Test
    void get_lowercasePath_findsVehicle() throws Exception {
        create("T5-GET-1", "TRUCK", "Jane").andExpect(status().isCreated());
        mvc.perform(get("/api/vehicles/t5-get-1").header("Authorization", AuthHelper.bearer(mvc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate").value("T5-GET-1"));
    }
}
