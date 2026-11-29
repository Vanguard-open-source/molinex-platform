package com.molinex.platform.iam.interfaces.acl;
import com.molinex.platform.iam.domain.repositories.MillRepository;
import com.molinex.platform.shared.application.tenancy.MillDirectory;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import java.util.List;
@Component @RequiredArgsConstructor
public class MillDirectoryFacade implements MillDirectory {
    private final MillRepository mills;
    public List<Long> activeMillIds() { return mills.findActive().stream().map(mill -> mill.getId().value()).toList(); }
}

