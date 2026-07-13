package com.example.attendance.attendance.service;

import com.example.attendance.attendance.entity.AttendanceRecord;
import com.example.attendance.attendance.repository.AttendanceRecordRepository;
import com.example.attendance.department.entity.Department;
import com.example.attendance.employee.entity.Employee;
import com.example.attendance.employee.entity.Role;
import com.example.attendance.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttendanceMemoServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2025-01-15T09:00:00Z");
    private static final ZoneId ZONE_TOKYO = ZoneId.of("Asia/Tokyo");
    private static final LocalDate TODAY_TOKYO = LocalDate.of(2025, 1, 15);

    @Mock
    private AttendanceRecordRepository attendanceRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    private AttendanceServiceImpl service;

    private Employee employee;
    private Department department;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(FIXED_INSTANT, ZONE_TOKYO);
        service = new AttendanceServiceImpl(attendanceRepository, employeeRepository, clock);

        department = Department.builder()
                .id(UUID.randomUUID())
                .name("Engineering")
                .build();

        employee = Employee.builder()
                .id(UUID.randomUUID())
                .name("田中太郎")
                .email("tanaka@example.com")
                .password("hashed")
                .department(department)
                .role(Role.EMPLOYEE)
                .isManager(false)
                .hireDate(LocalDate.of(2024, 4, 1))
                .build();
    }

    @Nested
    @DisplayName("出勤メモ保存")
    class SaveClockInMemo {

        @Test
        @DisplayName("出勤打刻後にメモを保存できる")
        void saveMemo_clockIn_savesMemo() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(FIXED_INSTANT)
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.saveClockInMemo(recordId, employee.getId(), "電車遅延のため遅刻");

            // Assert
            assertThat(result.clockInMemo()).isEqualTo("電車遅延のため遅刻");
        }

        @Test
        @DisplayName("200文字を超えるメモはバリデーションエラーになる")
        void saveMemo_tooLong_throwsError() {
            // Arrange
            var recordId = UUID.randomUUID();
            var longMemo = "あ".repeat(201);

            // Act & Assert
            assertThatThrownBy(() -> service.saveClockInMemo(recordId, employee.getId(), longMemo))
                    .isInstanceOf(ResponseStatusException.class);
        }

        @Test
        @DisplayName("他人のレコードにはメモを保存できない")
        void saveMemo_otherEmployee_throwsForbidden() {
            // Arrange
            var recordId = UUID.randomUUID();
            var otherEmployee = Employee.builder()
                    .id(UUID.randomUUID())
                    .name("佐藤花子")
                    .email("sato@example.com")
                    .password("hashed")
                    .department(department)
                    .role(Role.EMPLOYEE)
                    .isManager(false)
                    .hireDate(LocalDate.of(2024, 4, 1))
                    .build();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(otherEmployee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(FIXED_INSTANT)
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));

            // Act & Assert
            assertThatThrownBy(() -> service.saveClockInMemo(recordId, employee.getId(), "メモ"))
                    .isInstanceOf(ResponseStatusException.class);
        }
    }

    @Nested
    @DisplayName("退勤メモ保存")
    class SaveClockOutMemo {

        @Test
        @DisplayName("退勤打刻後にメモを保存できる")
        void saveMemo_clockOut_savesMemo() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(Instant.parse("2025-01-14T23:00:00Z"))
                    .clockOut(FIXED_INSTANT)
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.saveClockOutMemo(recordId, employee.getId(), "体調不良で早退");

            // Assert
            assertThat(result.clockOutMemo()).isEqualTo("体調不良で早退");
        }
    }

    @Nested
    @DisplayName("メモ編集")
    class EditMemo {

        @Test
        @DisplayName("当日中であればメモを編集できる")
        void editMemo_sameDay_updatesSuccessfully() {
            // Arrange
            var recordId = UUID.randomUUID();
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(FIXED_INSTANT)
                    .clockInMemo("最初のメモ")
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));
            when(attendanceRepository.save(any(AttendanceRecord.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // Act
            var result = service.saveClockInMemo(recordId, employee.getId(), "編集後のメモ");

            // Assert
            assertThat(result.clockInMemo()).isEqualTo("編集後のメモ");
        }

        @Test
        @DisplayName("翌日以降はメモを編集できない")
        void editMemo_nextDay_throwsError() {
            // Arrange
            var recordId = UUID.randomUUID();
            var yesterday = TODAY_TOKYO.minusDays(1);
            var record = AttendanceRecord.builder()
                    .id(recordId)
                    .employee(employee)
                    .workDate(yesterday)
                    .clockIn(Instant.parse("2025-01-13T23:00:00Z"))
                    .clockInMemo("昨日のメモ")
                    .build();
            when(attendanceRepository.findById(recordId)).thenReturn(Optional.of(record));

            // Act & Assert
            assertThatThrownBy(() -> service.saveClockInMemo(recordId, employee.getId(), "変更しようとする"))
                    .isInstanceOf(ResponseStatusException.class);
        }
    }

    @Nested
    @DisplayName("ステータス取得時にメモが含まれる")
    class GetTodayStatusWithMemo {

        @Test
        @DisplayName("当日ステータスのレスポンスにメモが含まれる")
        void getTodayStatus_withMemo_returnsMemoInResponse() {
            // Arrange
            var record = AttendanceRecord.builder()
                    .id(UUID.randomUUID())
                    .employee(employee)
                    .workDate(TODAY_TOKYO)
                    .clockIn(FIXED_INSTANT)
                    .clockInMemo("客先直行")
                    .build();
            when(attendanceRepository.findByEmployeeIdAndWorkDate(employee.getId(), TODAY_TOKYO))
                    .thenReturn(java.util.List.of(record));

            // Act
            var result = service.getTodayStatus(employee.getId());

            // Assert
            assertThat(result.records()).hasSize(1);
            assertThat(result.records().get(0).clockInMemo()).isEqualTo("客先直行");
        }
    }
}
