package testflow.TestFlow.http.testcase.request;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import testflow.TestFlow.application.testCase.input.CreateTestCaseInput;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;

import java.util.UUID;

public record CreateTestCaseRequest(
        @NotBlank
        @Size(min = 3, max = 150)
        String name,
        @NotNull
        UUID projectId,
        @NotNull
        UUID folderId,
        @Nullable
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String objective,
        @Nullable
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String preconditions
) {
    public CreateTestCaseInput toInput() {
        return new CreateTestCaseInput(
                name,
                new ProjectId(projectId),
                new FolderId(folderId),
                objective,
                preconditions
        );
    }
}
