package testflow.TestFlow.infrastructure.event.testCase;

import org.springframework.context.ApplicationEvent;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.testCase.TestCaseId;

public record TestCaseMovedEvent(
        String testCaseName,
        TestCaseId id,
        String oldFolderName,
        FolderId oldFolderId,
        String newFolderName,
        FolderId newFolderId,
        long duration
) {
}
