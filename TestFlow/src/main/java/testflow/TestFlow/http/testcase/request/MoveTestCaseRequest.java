package testflow.TestFlow.http.testcase.request;

import jakarta.validation.constraints.NotNull;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.testCase.TestCaseId;

import java.util.UUID;

public record MoveTestCaseRequest(@NotNull UUID newFolderId) {
    public FolderId toTestCaseId() { return new FolderId(newFolderId); }
}
