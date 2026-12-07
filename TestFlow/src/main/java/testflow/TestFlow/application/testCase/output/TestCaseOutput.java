package testflow.TestFlow.application.testCase.output;

import reactor.core.publisher.Sinks;
import testflow.TestFlow.application.folder.output.FolderOutput;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.testCase.TestCase;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

public record TestCaseOutput(
        String id,
        String projectId,
        String folderId,
        String name,
        String objective,
        String preconditions,
        List<TestStepOutput> steps
) implements Serializable {
    public record TestStepOutput(
            String id,
            Integer stepOrder,
            String action,
            String expectedResult
    ) implements Serializable {}

    public static TestCaseOutput from(TestCase testCase) {
        return new TestCaseOutput(
                testCase.getId().id().toString(),
                testCase.getProjectId().id().toString(),
                testCase.getFolderId().id().toString(),
                testCase.getName().isBlank() ? "" : testCase.getName(),
                testCase.getObjective() != null ? testCase.getObjective() : "",
                testCase.getPreconditions(),
                testCase.getSteps().stream()
                        .map(step -> new TestStepOutput(
                                step.getId().id().toString(),
                                step.getStepOrder(),
                                step.getAction(),
                                step.getExpectedResult()
                        ))
                        .toList()
        );
    }
}