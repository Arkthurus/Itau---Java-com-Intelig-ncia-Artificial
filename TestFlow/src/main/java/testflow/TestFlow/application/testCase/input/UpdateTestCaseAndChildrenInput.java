package testflow.TestFlow.application.testCase.input;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UpdateTestCaseAndChildrenInput(
        @NotBlank
        @Size(min = 3, max = 150)
        String name,
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String objective,
        @Pattern(regexp = "(?s).*\\S.*")
        @Size(min = 3)
        String preconditions,
        @NotNull
        @Valid
        List<TestStepInput> steps
) {
    public record TestStepInput(
            @Nullable
            UUID id,
            @NotNull
            @Positive
            Integer stepOrder,
            @NotBlank
            @Size(min = 10)
            String action,
            @NotBlank
            @Size(min = 10)
            String expectedResult
    ) {}
}
