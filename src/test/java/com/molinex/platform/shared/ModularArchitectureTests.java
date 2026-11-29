package com.molinex.platform.shared;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ModularArchitectureTests {
    @Test void newContextsDoNotImportOtherContextsDomainOrPersistenceModels() throws Exception {
        var root=Path.of("src/main/java/com/molinex/platform");
        for(var context:List.of("commercial","intelligence","reporting")) {
            try(var files=Files.walk(root.resolve(context))) {
                for(var file:files.filter(p->p.toString().endsWith(".java")).toList()) {
                    for(var line:Files.readAllLines(file)) {
                        if(!line.startsWith("import com.molinex.platform.")) continue;
                        var imported=line.substring("import com.molinex.platform.".length());
                        assertTrue(imported.startsWith(context+".") || imported.startsWith("shared.") ||
                                imported.startsWith("iam.interfaces.acl.") || imported.startsWith("assets.interfaces.acl.") || imported.startsWith("commercial.interfaces.acl."),file+": "+line);
                    }
                }
            }
        }
    }
    @Test void purchaseAndRegistrationControllersDependOnApplicationContracts() throws Exception {
        var root=Path.of("src/main/java/com/molinex/platform");
        for(String file:List.of("commercial/interfaces/rest/PlanPurchasesController.java","iam/interfaces/rest/RegistrationsController.java")){
            var code=Files.readString(root.resolve(file));
            assertFalse(code.contains("application.internal."),file);
        }
        assertTrue(Files.exists(root.resolve("commercial/application/commandservices/PlanPurchaseCommandService.java")));
        assertTrue(Files.exists(root.resolve("commercial/application/queryservices/PlanPurchaseQueryService.java")));
    }
    @Test void newDomainModelsAreIndependentOfJpaAndInfrastructure() throws Exception {
        for(var context:List.of("commercial","production","intelligence","reporting")) {
            try(var files=Files.walk(Path.of("src/main/java/com/molinex/platform",context,"domain"))) {
                for(var file:files.filter(p->p.toString().endsWith(".java")).toList()) {
                    var source=Files.readString(file);
                    assertFalse(source.contains("import jakarta.persistence"),file.toString());
                    assertFalse(source.contains(".infrastructure."),file.toString());
                }
            }
        }
    }
}
