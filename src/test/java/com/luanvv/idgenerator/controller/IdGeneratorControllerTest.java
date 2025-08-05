package com.luanvv.idgenerator.controller;

import com.luanvv.idgenerator.service.IdGeneratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(IdGeneratorController.class)
class IdGeneratorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IdGeneratorService idGeneratorService;

    @Test
    void generateUUID_ShouldReturnUUID() throws Exception {
        // Given
        String mockUuid = "test-uuid-123";
        when(idGeneratorService.generateUUID()).thenReturn(mockUuid);

        // When & Then
        mockMvc.perform(get("/api/v1/ids/uuid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mockUuid))
                .andExpect(jsonPath("$.type").value("UUID"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.server_port").exists())
                .andExpect(jsonPath("$.application").exists());
    }

    @Test
    void generateSequentialId_ShouldReturnSequentialId() throws Exception {
        // Given
        Long mockId = 123L;
        when(idGeneratorService.generateSequentialId()).thenReturn(mockId);

        // When & Then
        mockMvc.perform(get("/api/v1/ids/sequential"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mockId))
                .andExpect(jsonPath("$.type").value("SEQUENTIAL"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.server_port").exists())
                .andExpect(jsonPath("$.application").exists());
    }

    @Test
    void health_ShouldReturnHealthStatus() throws Exception {
        mockMvc.perform(get("/api/v1/ids/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("ID Generator Service"))
                .andExpect(jsonPath("$.server_port").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
