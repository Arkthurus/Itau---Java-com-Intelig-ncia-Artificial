package testflow.TestFlow.application.testCase.testStep.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import testflow.TestFlow.domain.testCase.TestCaseId;

public record CreateTestStepInput(
        @NotNull
        TestCaseId testCaseId,
        @NotBlank
        @Size(min = 10)
        String action,
        @NotBlank
        @Size(min = 10)
        String expectedResult
) {

}
