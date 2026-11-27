package testflow.TestFlow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import testflow.TestFlow.application.project.usecases.CreateProjectUseCase;
import testflow.TestFlow.application.project.input.CreateProjectInput;
import testflow.TestFlow.application.project.output.ProjectOutput;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class createProjectUseCaseTest {

    @Autowired
    CreateProjectUseCase useCase;

    @Test
    void should_create_project_successfully(){
        String projectName = "TestFlow-" + UUID.randomUUID();
        var input = new CreateProjectInput(projectName);

        ProjectOutput output = useCase.execute(input);

        assertNotNull(output);
        assertNotNull(output.id());
        assertNotNull(output.name());
        assertEquals(projectName, output.name());
    }
}