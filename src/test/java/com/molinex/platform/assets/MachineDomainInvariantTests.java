package com.molinex.platform.assets;

import com.molinex.platform.assets.domain.model.aggregates.Machine;
import com.molinex.platform.assets.domain.model.valueobjects.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class MachineDomainInvariantTests {
    private Machine machine() {
        return new Machine(null, new MachineCode("M-1"), new MachineName("Husker"),
                new MachineModel("H-200"), MachineStatus.OPERATIONAL, Instant.now());
    }

    @Test void identityMustBePresentAndCannotChangeAfterAssignment() {
        var machine = machine();
        assertThrows(IllegalArgumentException.class, () -> machine.assignId(null));
        machine.assignId(new MachineId(1L));
        assertDoesNotThrow(() -> machine.assignId(new MachineId(1L)));
        assertThrows(IllegalArgumentException.class, () -> machine.assignId(new MachineId(2L)));
        assertEquals(new MachineId(1L), machine.getId());
    }

    @Test void identifiersAndTextRespectTheirStorageLimits() {
        assertThrows(IllegalArgumentException.class, () -> new MachineId(0L));
        assertThrows(IllegalArgumentException.class, () -> new MachineCode(" "));
        assertThrows(IllegalArgumentException.class, () -> new MachineCode("x".repeat(51)));
        assertThrows(IllegalArgumentException.class, () -> new MachineName("x".repeat(121)));
        assertThrows(IllegalArgumentException.class, () -> new MachineModel("x".repeat(121)));
        assertDoesNotThrow(() -> new MachineCode("x".repeat(50)));
        assertDoesNotThrow(() -> new MachineName("x".repeat(120)));
        assertDoesNotThrow(() -> new MachineModel("x".repeat(120)));
    }

    @Test void statusIsRequiredButLegacyTimestampMayBeUnknown() {
        assertThrows(IllegalArgumentException.class, () -> new Machine(null, new MachineCode("M-1"),
                new MachineName("Husker"), new MachineModel("H-200"), null, Instant.now()));
        var legacy = new Machine(new MachineId(1L), new MachineCode("M-1"), new MachineName("Husker"),
                new MachineModel("H-200"), MachineStatus.OPERATIONAL, null);
        assertNull(legacy.getStatusChangedAt());
    }
}
