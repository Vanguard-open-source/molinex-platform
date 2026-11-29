package com.molinex.platform.assets.application.acl;
import com.molinex.platform.assets.interfaces.acl.AssetContextFacade;
import com.molinex.platform.assets.domain.repositories.MachineRepository;
import com.molinex.platform.assets.domain.model.valueobjects.MachineId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class AssetContextFacadeImpl implements AssetContextFacade {
    private final MachineRepository machines;
    public boolean machineExists(Long machineId) { return machines.findById(new MachineId(machineId)).isPresent(); }
}

