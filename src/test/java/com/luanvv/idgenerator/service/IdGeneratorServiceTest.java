package com.luanvv.idgenerator.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class IdGeneratorServiceTest {

    @InjectMocks
    private IdGeneratorService idGeneratorService;

    @Test
    void generateUUID_ShouldReturnValidUUID() {
        // When
        String uuid = idGeneratorService.generateUUID();

        // Then
        assertNotNull(uuid);
        assertTrue(uuid.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));
    }

    @Test
    void generateSequentialId_ShouldReturnIncrementingIds() {
        // When
        Long id1 = idGeneratorService.generateSequentialId();
        Long id2 = idGeneratorService.generateSequentialId();

        // Then
        assertNotNull(id1);
        assertNotNull(id2);
        assertTrue(id2 > id1);
    }
}
