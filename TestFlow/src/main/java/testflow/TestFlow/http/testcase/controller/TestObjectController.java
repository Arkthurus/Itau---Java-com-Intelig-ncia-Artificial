package testflow.TestFlow.http.testcase.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.application.testCase.usecases.CreateTestCaseAndChildrenUseCase;
import testflow.TestFlow.application.testCase.usecases.MoveTestCaseUseCase;
import testflow.TestFlow.application.testCase.usecases.UpdateTestCaseAndChildrenUseCase;
import testflow.TestFlow.application.testCase.usecases.DeleteTestCaseUseCase;
import testflow.TestFlow.application.testCase.testStep.usecases.DeleteTestStepUseCase;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.http.testcase.request.CreateTestCaseRequest;
import testflow.TestFlow.http.testcase.request.UpdateTestCaseAndChildrenRequest;

import java.util.UUID;

@RestController
public class TestObjectController {
    private final CreateTestCaseAndChildrenUseCase createTestCaseAndChildrenUseCase;
    private final UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase;
    private final MoveTestCaseUseCase moveTestCaseUseCase;
    private final DeleteTestCaseUseCase deleteTestCaseUseCase;
    private final DeleteTestStepUseCase deleteTestStepUseCase;

    public TestObjectController(
            CreateTestCaseAndChildrenUseCase createTestCaseAndChildrenUseCase,
            UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase,
            MoveTestCaseUseCase moveTestCaseUseCase,
            DeleteTestCaseUseCase deleteTestCaseUseCase,
            DeleteTestStepUseCase deleteTestStepUseCase
    ) {
        this.createTestCaseAndChildrenUseCase = createTestCaseAndChildrenUseCase;
        this.updateTestCaseAndChildrenUseCase = updateTestCaseAndChildrenUseCase;
        this.moveTestCaseUseCase = moveTestCaseUseCase;
        this.deleteTestCaseUseCase = deleteTestCaseUseCase;
        this.deleteTestStepUseCase = deleteTestStepUseCase;
    }

    @PatchMapping("/projects/{projectId}/folders/{folderId}/testCases/{id}")
    @ResponseStatus(HttpStatus.OK)
    public TestCaseOutput updateTestCase(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @PathVariable UUID id,
            @RequestBody @Valid UpdateTestCaseAndChildrenRequest request
    ) {
        TestCaseOutput updatedTestCase = updateTestCaseAndChildrenUseCase.execute(id, request.toInput());
        return updatedTestCase;
    }

    @PostMapping("/projects/{projectId}/folders/{folderId}/testCases")
    @ResponseStatus(HttpStatus.CREATED)
    public TestCaseOutput createTestCase(
            @PathVariable UUID projectId,
            @PathVariable UUID folderId,
            @RequestBody @Valid CreateTestCaseRequest request
    ) {
        TestCaseOutput createdTestCase = createTestCaseAndChildrenUseCase.execute(
                new ProjectId(projectId),
                new FolderId(folderId),
                request.toInput());
        return createdTestCase;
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
