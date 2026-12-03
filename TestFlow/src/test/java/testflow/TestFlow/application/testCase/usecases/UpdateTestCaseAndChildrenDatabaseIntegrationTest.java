package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import testflow.TestFlow.application.testCase.input.UpdateTestCaseAndChildrenInput;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class UpdateTestCaseAndChildrenDatabaseIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UpdateTestCaseAndChildrenUseCase useCase;

    private UUID projectId;
    private UUID folderId;
    private UUID testCaseId;

    @BeforeEach
    void insertFixture() {
        projectId = UUID.randomUUID();
        folderId = UUID.randomUUID();
        testCaseId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO project (id, name, created_on) VALUES (?, ?, CURRENT_TIMESTAMP)",
                projectId, "integration-" + projectId
        );
        jdbcTemplate.update(
                "INSERT INTO folder (id, name, project_id, parent_folder_id, created_on) " +
                        "VALUES (?, ?, ?, NULL, CURRENT_TIMESTAMP)",
                folderId, "Pasta de integração", projectId
        );
        jdbcTemplate.update(
                "INSERT INTO testcase (id, projectid, folderid, name, objective, preconditions, created_on) " +
                        "VALUES (?, ?, ?, ?, NULL, NULL, CURRENT_TIMESTAMP)",
                testCaseId, projectId, folderId, "Caso original"
        );
    }

    @AfterEach
    void removeFixture() {
        if (projectId != null) {
            jdbcTemplate.update("DELETE FROM project WHERE id = ?", projectId);
        }
    }

    @Test
    void rollsBackEarlierCaseUpdateWhenALaterStepUpdateFails() {
        UUID stepId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO teststep (id, testcaseid, steporder, action, expectedresult) VALUES (?, ?, 1, ?, ?)",
                stepId, testCaseId, "Ação válida original", "Resultado válido original"
        );

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(
                testCaseId,
                new UpdateTestCaseAndChildrenInput(
                        "Nome atualizado",
                        null,
                        null,
                        List.of(new UpdateTestCaseAndChildrenInput.TestStepInput(
                                stepId, 1, "   ", "Resultado válido original"
                        ))
                )
        ));

        assertEquals("Caso original", jdbcTemplate.queryForObject(
                "SELECT name FROM testcase WHERE id = ?", String.class, testCaseId
        ));
    }

    @Test
    void commitsStepReorderingWithDeferredUniqueOrderConstraint() {
        UUID firstStepId = UUID.randomUUID();
        UUID secondStepId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO teststep (id, testcaseid, steporder, action, expectedresult) VALUES (?, ?, 1, ?, ?)",
                firstStepId, testCaseId, "Ação número um", "Resultado esperado um"
        );
        jdbcTemplate.update(
                "INSERT INTO teststep (id, testcaseid, steporder, action, expectedresult) VALUES (?, ?, 2, ?, ?)",
                secondStepId, testCaseId, "Ação número dois", "Resultado esperado dois"
        );

        useCase.execute(testCaseId, new UpdateTestCaseAndChildrenInput(
                "Caso original",
                null,
                null,
                List.of(
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                secondStepId, 1, "Ação número dois", "Resultado esperado dois"
                        ),
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                firstStepId, 2, "Ação número um", "Resultado esperado um"
                        )
                )
        ));

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT steporder FROM teststep WHERE id = ?", Integer.class, secondStepId
        ));
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT steporder FROM teststep WHERE id = ?", Integer.class, firstStepId
        ));
    }
}
