package testflow.TestFlow.infrastructure.event.testCase.testStep;

import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;

public record TestStepDeletedEvent(
        TestStepId testStepId,
        TestCaseId testCaseId,
        long durationMs
) {
}
