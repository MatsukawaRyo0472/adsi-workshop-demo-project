package com.example.attendance.attendance.controller;

import com.example.attendance.attendance.dto.AttendanceRecordResponse;
import com.example.attendance.attendance.service.AttendanceService;
import com.example.attendance.common.config.CorsConfig;
import com.example.attendance.common.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = AttendanceController.class,
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = {SecurityConfig.class, CorsConfig.class}
    )
)
@Import(AttendanceMemoControllerTest.TestSecurityConfig.class)
@ActiveProfiles("test")
class AttendanceMemoControllerTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class TestSecurityConfig {
        @Bean
        public SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendanceService attendanceService;

    private static final UUID EMPLOYEE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID RECORD_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    @DisplayName("PUT /api/attendance/{id}/memo で出勤メモを保存できる")
    void saveMemo_clockIn_returns200() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-15T00:00:00Z"),
                null,
                false,
                "電車遅延のため遅刻",
                null
        );
        when(attendanceService.saveClockInMemo(RECORD_ID, EMPLOYEE_ID, "電車遅延のため遅刻"))
                .thenReturn(response);

        // Act & Assert
        mockMvc.perform(put("/api/attendance/{id}/memo", RECORD_ID)
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .param("type", "clock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memo\": \"電車遅延のため遅刻\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clockInMemo").value("電車遅延のため遅刻"));
    }

    @Test
    @DisplayName("PUT /api/attendance/{id}/memo で退勤メモを保存できる")
    void saveMemo_clockOut_returns200() throws Exception {
        // Arrange
        var response = new AttendanceRecordResponse(
                RECORD_ID,
                LocalDate.of(2025, 1, 15),
                Instant.parse("2025-01-14T23:00:00Z"),
                Instant.parse("2025-01-15T08:00:00Z"),
                false,
                null,
                "体調不良で早退"
        );
        when(attendanceService.saveClockOutMemo(RECORD_ID, EMPLOYEE_ID, "体調不良で早退"))
                .thenReturn(response);

        // Act & Assert
        mockMvc.perform(put("/api/attendance/{id}/memo", RECORD_ID)
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .param("type", "clock-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memo\": \"体調不良で早退\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clockOutMemo").value("体調不良で早退"));
    }

    @Test
    @DisplayName("PUT /api/attendance/{id}/memo で200文字超はバリデーションエラー")
    void saveMemo_tooLong_returns400() throws Exception {
        // Arrange
        var longMemo = "あ".repeat(201);

        // Act & Assert
        mockMvc.perform(put("/api/attendance/{id}/memo", RECORD_ID)
                        .param("employeeId", EMPLOYEE_ID.toString())
                        .param("type", "clock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memo\": \"" + longMemo + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
