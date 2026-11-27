package testflow.TestFlow.http.testcase.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import testflow.TestFlow.application.testCase.usecases.UpdateTestCaseAndChildrenUseCase;
import testflow.TestFlow.application.testCase.usecases.DeleteTestCaseUseCase;
import testflow.TestFlow.application.testCase.testStep.usecases.DeleteTestStepUseCase;
import testflow.TestFlow.http.testcase.request.UpdateTestCaseAndChildrenRequest;

import java.util.UUID;

@RestController
public class TestObjectController {
    private final UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase;
    private final DeleteTestCaseUseCase deleteTestCaseUseCase;
    private final DeleteTestStepUseCase deleteTestStepUseCase;

    public TestObjectController(
            UpdateTestCaseAndChildrenUseCase updateTestCaseAndChildrenUseCase,
            DeleteTestCaseUseCase deleteTestCaseUseCase,
            DeleteTestStepUseCase deleteTestStepUseCase
    ) {
        this.updateTestCaseAndChildrenUseCase = updateTestCaseAndChildrenUseCase;
        this.deleteTestCaseUseCase = deleteTestCaseUseCase;
        this.deleteTestStepUseCase = deleteTestStepUseCase;
    }

    @PatchMapping("/testCases/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateTestCase(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateTestCaseAndChildrenRequest request
    ) {
        updateTestCaseAndChildrenUseCase.execute(id, request.toInput());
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
