package com.molinex.platform.intelligence.application.internal.outboundservices.acl;
import com.molinex.platform.assets.interfaces.acl.AssetContextFacade;
import com.molinex.platform.intelligence.application.outboundservices.MachineAvailabilityPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class ExternalAssetService implements MachineAvailabilityPort {
    private final AssetContextFacade assets;
    public boolean exists(Long machineId) { return assets.machineExists(machineId); }
}

