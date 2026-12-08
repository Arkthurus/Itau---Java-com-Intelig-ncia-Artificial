package testflow.TestFlow.http.testcase.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.application.testCase.output.TestCaseSummaryOutput;
import testflow.TestFlow.application.testCase.usecases.*;
import testflow.TestFlow.application.testCase.testStep.usecases.DeleteTestStepUseCase;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.http.testcase.request.CreateTestCaseRequest;
import testflow.TestFlow.http.testcase.request.MoveTestCaseRequest;
import testflow.TestFlow.http.testcase.request.UpdateTestCaseAndChildrenRequest;

import java.util.List;
import java.util.UUID;

@RestController
public class TestObjectController {
    private final CreateTestCaseAndChildrenUseCase createTestCaseAndChildrenUseCase;
    private final UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase;
    private final MoveTestCaseUseCase moveTestCaseUseCase;
    private final GetTestCaseByIdUseCase  getTestCaseByIdUseCase;
    private final FindAllTestCasesByFolderIdUseCase findAllTestCasesByFolderIdUseCase;
    private final DeleteTestCaseUseCase deleteTestCaseUseCase;
    private final DeleteTestStepUseCase deleteTestStepUseCase;


    public TestObjectController(
            CreateTestCaseAndChildrenUseCase createTestCaseAndChildrenUseCase,
            UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase,
            MoveTestCaseUseCase moveTestCaseUseCase, GetTestCaseByIdUseCase getTestCaseByIdUseCase, FindAllTestCasesByFolderIdUseCase findAllTestCasesByFolderIdUseCase,
            DeleteTestCaseUseCase deleteTestCaseUseCase,
            DeleteTestStepUseCase deleteTestStepUseCase
    ) {
        this.createTestCaseAndChildrenUseCase = createTestCaseAndChildrenUseCase;
        this.updateTestCaseAndChildrenUseCase = updateTestCaseAndChildrenUseCase;
        this.moveTestCaseUseCase = moveTestCaseUseCase;
        this.getTestCaseByIdUseCase = getTestCaseByIdUseCase;
        this.findAllTestCasesByFolderIdUseCase = findAllTestCasesByFolderIdUseCase;
        this.deleteTestCaseUseCase = deleteTestCaseUseCase;
        this.deleteTestStepUseCase = deleteTestStepUseCase;
    }

    @PatchMapping("/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}")
    @ResponseStatus(HttpStatus.OK)
    public TestCaseOutput updateTestCase(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @PathVariable UUID testCaseId,
            @RequestBody @Valid UpdateTestCaseAndChildrenRequest request
    ) {
        return updateTestCaseAndChildrenUseCase.execute(testCaseId, request.toInput());
    }

    @PostMapping("/projects/{projectId}/folders/{folderId}/testCases")
    @ResponseStatus(HttpStatus.CREATED)
    public TestCaseOutput createTestCase(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @RequestBody @Valid CreateTestCaseRequest request
    ) {
        return createTestCaseAndChildrenUseCase.execute(
                new ProjectId(projectId),
                new FolderId(folderId),
                request.toInput());
    }

    @PatchMapping("/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}/folder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveTestCase(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @PathVariable UUID testCaseId,
            @RequestBody @Valid MoveTestCaseRequest request
    ) {
        moveTestCaseUseCase.execute(
                new ProjectId(projectId),
                new FolderId(folderId),
                new TestCaseId(testCaseId),
                new FolderId(request.newFolderId()));
    }

    @GetMapping("/projects/{projectId}/folders/{folderId}/testCases/{testCaseId}")
    @ResponseStatus(HttpStatus.OK)
    public TestCaseOutput getTestCaseById(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @PathVariable UUID testCaseId
    ){
        return getTestCaseByIdUseCase.execute(new TestCaseId(testCaseId));
    }

    @GetMapping("/projects/{projectId}/folders/{folderId}/testCases")
    @ResponseStatus(HttpStatus.OK)
    public List<TestCaseSummaryOutput> findAllTestCasesbyFolderId(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId
    ){
         return findAllTestCasesByFolderIdUseCase.execute(new ProjectId(projectId), new FolderId(folderId));
    }

    @DeleteMapping("/testCases/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTestCase(@PathVariable UUID id) {
        deleteTestCaseUseCase.execute(id);
    }

    @DeleteMapping("/testCases/{testCaseId}/testSteps/{testStepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTestStep(
            @PathVariable UUID testCaseId,
            @PathVariable UUID testStepId
    ) {
        deleteTestStepUseCase.execute(testCaseId, testStepId);
    }
}
