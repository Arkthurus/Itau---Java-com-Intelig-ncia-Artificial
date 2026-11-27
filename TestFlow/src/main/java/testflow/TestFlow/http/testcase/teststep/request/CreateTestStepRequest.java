package testflow.TestFlow.http.testcase.teststep.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.testCase.TestCaseId;

public record CreateTestStepRequest(
        @NotNull
        TestCaseId testCaseId,

        @NotBlank
        @Size(min = 10)
        String action,

        @NotBlank
        @Size(min = 10)
        String expectedResult
) {
    public CreateTestStepInput toInput(){
        return new CreateTestStepInput(testCaseId, action, expectedResult);
    }
}
