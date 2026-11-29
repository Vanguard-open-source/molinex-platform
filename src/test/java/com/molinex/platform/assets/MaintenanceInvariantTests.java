package com.molinex.platform.assets;

import com.molinex.platform.assets.application.internal.commandservices.MaintenanceRecordCommandServiceImpl;
import com.molinex.platform.assets.domain.model.aggregates.*;
import com.molinex.platform.assets.domain.model.commands.RecordPreventiveMaintenanceCommand;
import com.molinex.platform.assets.domain.model.valueobjects.*;
import com.molinex.platform.assets.domain.repositories.*;
import com.molinex.platform.shared.application.result.ErrorType;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaintenanceInvariantTests {
    private static final Instant TIME = Instant.parse("2026-10-03T10:00:00Z");

    @Test void responsibleAndCorrectiveDetailsRespectStorageLimits() {
        assertThrows(IllegalArgumentException.class, () -> new TechnicianReference(0L, "Ana"));
        assertThrows(IllegalArgumentException.class, () -> new TechnicianReference(1L, "x".repeat(151)));
        assertThrows(IllegalArgumentException.class, () -> new CorrectiveMaintenanceDetails("Failure", null, " ", 0));
        assertThrows(IllegalArgumentException.class, () -> new CorrectiveMaintenanceDetails("Failure", null, "Fix", -1));
        assertThrows(IllegalArgumentException.class, () -> new CorrectiveMaintenanceDetails("x".repeat(2001), null, "Fix", 0));
        assertDoesNotThrow(() -> new CorrectiveMaintenanceDetails("x".repeat(2000), null, "Fix", 0));
    }

    @Test void preventiveMaintenanceRejectsCorrectiveInformationAndNullIdentity() {
        var responsible = new TechnicianReference(1L, "Ana");
        assertThrows(IllegalArgumentException.class, () -> new MaintenanceRecord(null, new MachineId(1L),
                MaintenanceType.PREVENTIVE, TIME, new MaintenanceDescription("Inspection"), responsible,
                new AnomalyReference(1L), null));
        var record = new MaintenanceRecord(null, new MachineId(1L), MaintenanceType.PREVENTIVE,
                TIME, new MaintenanceDescription("Inspection"), responsible, null, null);
        assertThrows(IllegalArgumentException.class, () -> record.assignId(null));
        record.assignId(new MaintenanceRecordId(1L));
        assertThrows(IllegalArgumentException.class, () -> record.assignId(new MaintenanceRecordId(2L)));
    }

    @Test void persistenceConflictsAndFailuresAreReturnedWithoutLeakingDatabaseDetails() {
        var records = mock(MaintenanceRecordRepository.class);
        var machines = mock(MachineRepository.class);
        when(machines.findById(new MachineId(1L))).thenReturn(Optional.of(new Machine(new MachineId(1L),
                new MachineCode("M-1"), new MachineName("Husker"), new MachineModel("H-200"), MachineStatus.OPERATIONAL, TIME)));
        var service = new MaintenanceRecordCommandServiceImpl(records, machines);
        var command = new RecordPreventiveMaintenanceCommand(1L, TIME, "Inspection", 1L, "Ana");
        when(records.save(any())).thenThrow(new DataIntegrityViolationException("private database detail"));
        var conflict = service.handle(command);
        assertFalse(conflict.isSuccess());
        assertEquals(ErrorType.CONFLICT, conflict.error().type());
        assertFalse(conflict.error().message().contains("private database detail"));
        doThrow(new IllegalStateException("private database detail")).when(records).save(any());
        var failure = service.handle(command);
        assertEquals(ErrorType.INTERNAL, failure.error().type());
        assertFalse(failure.error().message().contains("private database detail"));
    }
}
