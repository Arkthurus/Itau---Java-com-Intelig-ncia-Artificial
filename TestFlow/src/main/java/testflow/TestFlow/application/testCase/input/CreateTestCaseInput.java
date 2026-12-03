package testflow.TestFlow.application.testCase.input;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;

import java.util.List;

public record CreateTestCaseInput(
        @NotBlank
        @Size(min = 3, max = 150)
        String name,
        @NotNull
        ProjectId projectId,
        @NotNull
        FolderId folderId,
        @Nullable
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String objective,
        @Nullable
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String preconditions,
        @NotNull
        List<@Valid CreateTestStepInput>steps
) {
}
