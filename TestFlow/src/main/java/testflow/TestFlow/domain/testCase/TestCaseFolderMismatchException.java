package testflow.TestFlow.domain.testCase;

import testflow.TestFlow.domain.folder.FolderId;

public class TestCaseFolderMismatchException extends RuntimeException {
    public TestCaseFolderMismatchException(TestCaseId testCaseId, FolderId folderId) {
        super(
                "A pasta " + folderId
                        + " não pertence ao projeto do caso de teste " + testCaseId + "."
        );
    }
}
