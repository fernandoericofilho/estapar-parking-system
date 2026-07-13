package com.estapar.parking.controller;

import com.estapar.parking.dto.WebhookEventDto;
import com.estapar.parking.exception.GarageFullException;
import com.estapar.parking.exception.InvalidEventException;
import com.estapar.parking.exception.ResourceNotFoundException;
import com.estapar.parking.service.ParkingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WebhookController.class)
class WebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ParkingService parkingService;

    @Test
    void entryEventReturns200OnSuccess() throws Exception {
        doNothing().when(parkingService).handleEntry(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "ENTRY",
                  "entry_time": "2025-01-01T12:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk());
    }

    @Test
    void parkedEventReturns200OnSuccess() throws Exception {
        doNothing().when(parkingService).handleParked(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "PARKED",
                  "lat": -23.5,
                  "lng": -46.6
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk());
    }

    @Test
    void exitEventReturns200OnSuccess() throws Exception {
        doNothing().when(parkingService).handleExit(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "EXIT",
                  "exit_time": "2025-01-01T13:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk());
    }

    @Test
    void unknownEventTypeReturns400() throws Exception {
        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "INVALID"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void garageFullReturns409() throws Exception {
        doThrow(new GarageFullException("Garage full")).when(parkingService).handleEntry(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "ENTRY",
                  "entry_time": "2025-01-01T12:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void invalidEventThrowsReturns400() throws Exception {
        doThrow(new InvalidEventException("Invalid event")).when(parkingService).handleEntry(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "ENTRY",
                  "entry_time": "2025-01-01T12:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void resourceNotFoundReturns404() throws Exception {
        doThrow(new ResourceNotFoundException("Spot not found")).when(parkingService).handleParked(any());

        String json = """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "PARKED",
                  "lat": -23.5,
                  "lng": -46.6
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void missingEventTypeReturns400() throws Exception {
        String json = """
                {
                  "license_plate": "ZUL0001"
                }
                """;

        mockMvc.perform(post("/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
