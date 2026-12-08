package testflow.TestFlow.http.testcase.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import testflow.TestFlow.application.testCase.input.CreateTestCaseInput;
import testflow.TestFlow.application.testCase.input.UpdateTestCaseAndChildrenInput;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.application.testCase.output.TestCaseSummaryOutput;
import testflow.TestFlow.application.testCase.usecases.CreateTestCaseAndChildrenUseCase;
import testflow.TestFlow.application.testCase.usecases.DeleteTestCaseUseCase;
import testflow.TestFlow.application.testCase.usecases.FindAllTestCasesByFolderIdUseCase;
import testflow.TestFlow.application.testCase.usecases.GetTestCaseByIdUseCase;
import testflow.TestFlow.application.testCase.usecases.MoveTestCaseUseCase;
import testflow.TestFlow.application.testCase.usecases.UpdateTestCaseAndChildrenUseCase;
import testflow.TestFlow.application.testCase.testStep.usecases.DeleteTestStepUseCase;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.http.GlobalExceptionHandler;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TestObjectControllerTest {
    private MockMvc mockMvc;
    private CreateTestCaseAndChildrenUseCase createUseCase;
    private UpdateTestCaseAndChildrenUseCase updateUseCase;
    private MoveTestCaseUseCase moveUseCase;
    private GetTestCaseByIdUseCase getByIdUseCase;
    private FindAllTestCasesByFolderIdUseCase findByFolderUseCase;
    private DeleteTestCaseUseCase deleteTestCaseUseCase;
    private DeleteTestStepUseCase deleteTestStepUseCase;

    @BeforeEach
    void setUp() {
        createUseCase = mock(CreateTestCaseAndChildrenUseCase.class);
        updateUseCase = mock(UpdateTestCaseAndChildrenUseCase.class);
        moveUseCase = mock(MoveTestCaseUseCase.class);
        getByIdUseCase = mock(GetTestCaseByIdUseCase.class);
        findByFolderUseCase = mock(FindAllTestCasesByFolderIdUseCase.class);
        deleteTestCaseUseCase = mock(DeleteTestCaseUseCase.class);
        deleteTestStepUseCase = mock(DeleteTestStepUseCase.class);

        TestObjectController controller = new TestObjectController(
                createUseCase,
                updateUseCase,
                moveUseCase,
                getByIdUseCase,
                findByFolderUseCase,
                deleteTestCaseUseCase,
                deleteTestStepUseCase
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createsTestCaseAndReturnsCreatedOutput() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();
        UUID testCaseId = UUID.randomUUID();
        when(createUseCase.execute(any(ProjectId.class), any(FolderId.class), any(CreateTestCaseInput.class)))
                .thenReturn(output(testCaseId, projectId, folderId));

        mockMvc.perform(post("/projects/{projectId}/folders/{folderId}/testCases", projectId, folderId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"Caso de login","objective":"Validar acesso","preconditions":null,"steps":[]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(testCaseId.toString()))
                .andExpect(jsonPath("$.folderId").value(folderId.toString()))
                .andExpect(jsonPath("$.steps").isArray());

        verify(createUseCase).execute(
                new ProjectId(projectId),
                new FolderId(folderId),
                new CreateTestCaseInput("Caso de login", "Validar acesso", null, List.of())
        );
    }

    @Test
    void rejectsInvalidCreateRequest() throws Exception {
        mockMvc.perform(post(
                        "/projects/{projectId}/folders/{folderId}/testCases",
                        UUID.randomUUID(),
                        UUID.randomUUID()
                )
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name":" ","objective":null,"preconditions":null,"steps":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getsTestCaseByIdAndReturnsItsSteps() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();
        UUID testCaseId = UUID.randomUUID();
        TestCaseOutput output = output(testCaseId, projectId, folderId);
        when(getByIdUseCase.execute(new TestCaseId(testCaseId))).thenReturn(output);

        mockMvc.perform(get(
                        "/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}",
                        projectId,
                        folderId,
                        testCaseId
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testCaseId.toString()))
                .andExpect(jsonPath("$.steps[0].action").value("Abrir a página inicial"));

        verify(getByIdUseCase).execute(new TestCaseId(testCaseId));
    }

    @Test
    void listsTestCaseSummariesForFolder() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();
        TestCaseSummaryOutput summary = new TestCaseSummaryOutput(UUID.randomUUID().toString(), "Caso de login");
        when(findByFolderUseCase.execute(new ProjectId(projectId), new FolderId(folderId)))
                .thenReturn(List.of(summary));

        mockMvc.perform(get("/projects/{projectId}/folders/{folderId}/testCases", projectId, folderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Caso de login")));

        verify(findByFolderUseCase).execute(new ProjectId(projectId), new FolderId(folderId));
    }

    @Test
    void updatesTestCaseAndReturnsOk() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();
        UUID testCaseId = UUID.randomUUID();
        when(updateUseCase.execute(any(UUID.class), any(UpdateTestCaseAndChildrenInput.class)))
                .thenReturn(output(testCaseId, projectId, folderId));

        mockMvc.perform(patch(
                        "/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}",
                        projectId,
                        folderId,
                        testCaseId
                )
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"Caso atualizado","objective":null,"preconditions":null,"steps":[]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testCaseId.toString()));

        verify(updateUseCase).execute(eq(testCaseId), any(UpdateTestCaseAndChildrenInput.class));
    }

    @Test
    void movesTestCaseAndReturnsNoContent() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();
        UUID testCaseId = UUID.randomUUID();
        UUID newFolderId = UUID.randomUUID();

        mockMvc.perform(patch(
                        "/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}/folder",
                        projectId,
                        folderId,
                        testCaseId
                )
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"newFolderId":"%s"}
                                """.formatted(newFolderId)))
                .andExpect(status().isNoContent());

        verify(moveUseCase).execute(
                new ProjectId(projectId),
                new FolderId(folderId),
                new TestCaseId(testCaseId),
                new FolderId(newFolderId)
        );
    }

    @Test
    void deletesTestCaseAndReturnsNoContent() throws Exception {
        UUID testCaseId = UUID.randomUUID();

        mockMvc.perform(delete("/testCases/{id}", testCaseId))
                .andExpect(status().isNoContent());

        verify(deleteTestCaseUseCase).execute(testCaseId);
    }

    @Test
    void deletesTestStepAndReturnsNoContent() throws Exception {
        UUID testCaseId = UUID.randomUUID();
        UUID testStepId = UUID.randomUUID();

        mockMvc.perform(delete("/testCases/{testCaseId}/testSteps/{testStepId}", testCaseId, testStepId))
                .andExpect(status().isNoContent());

        verify(deleteTestStepUseCase).execute(testCaseId, testStepId);
    }

    private static TestCaseOutput output(UUID testCaseId, UUID projectId, UUID folderId) {
        return new TestCaseOutput(
                testCaseId.toString(),
                projectId.toString(),
                folderId.toString(),
                "Caso de login",
                "Validar acesso",
                null,
                List.of(new TestCaseOutput.TestStepOutput(
                        UUID.randomUUID().toString(),
                        1,
                        "Abrir a página inicial",
                        "A página inicial deve carregar"
                ))
        );
    }
}
