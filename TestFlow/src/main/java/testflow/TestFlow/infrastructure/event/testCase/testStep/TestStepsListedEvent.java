package testflow.TestFlow.infrastructure.event.testCase.testStep;

import testflow.TestFlow.domain.testCase.TestCaseId;

public record TestStepsListedEvent(
        TestCaseId testCaseId,
        int count,
        long durationMs
) {
}
