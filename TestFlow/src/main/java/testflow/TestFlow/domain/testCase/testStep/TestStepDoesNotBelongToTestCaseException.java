package testflow.TestFlow.domain.testCase.testStep;

import testflow.TestFlow.domain.testCase.TestCaseId;

public class TestStepDoesNotBelongToTestCaseException extends RuntimeException {
    public TestStepDoesNotBelongToTestCaseException(
            TestStepId testStepId,
            TestCaseId testCaseId
    ) {
        super(
                "O passo " + testStepId
                        + " não pertence ao caso de teste " + testCaseId + "."
        );
    }
}
