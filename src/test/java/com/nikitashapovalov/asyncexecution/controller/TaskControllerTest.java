package com.nikitashapovalov.asyncexecution.controller;

import com.nikitashapovalov.asyncexecution.dto.TaskResponseDto;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.exception.GlobalExceptionHandler;
import com.nikitashapovalov.asyncexecution.service.TaskQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TaskController.class)
@Import(GlobalExceptionHandler.class)
class TaskControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TaskQueryService taskQueryService;

    @Test
    void returnsTaskStatus() throws Exception {
        UUID id = UUID.randomUUID();
        when(taskQueryService.getById(id)).thenReturn(new TaskResponseDto(
                id, "a", 1000, TaskStatus.NEW, 0, "Created", null, null,
                0, 3, null, Instant.now(), null, null, Instant.now()
        ));
        mvc.perform(get("/api/tasks/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    void badUuidReturns400() throws Exception {
        when(taskQueryService.getById(any())).thenThrow(new IllegalArgumentException("bad"));
        mvc.perform(get("/api/tasks/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }
}
