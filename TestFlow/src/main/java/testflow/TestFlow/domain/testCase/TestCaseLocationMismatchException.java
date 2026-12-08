package testflow.TestFlow.domain.testCase;

import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;

public class TestCaseLocationMismatchException extends RuntimeException {
    public TestCaseLocationMismatchException(
            TestCaseId testCaseId,
            FolderId folderId,
            ProjectId projectId
    ) {
        super(
                "Os IDs de projeto (" + projectId.id()
                        + ") e pasta (" + folderId.id()
                        + ") informados na URL não correspondem aos do caso de teste "
                        + testCaseId.id() + "."
        );
    }
}
