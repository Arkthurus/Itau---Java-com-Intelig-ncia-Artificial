package testflow.TestFlow.http.testcase.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateTestCaseAndChildrenRequestValidationTest {
    private static Validator validator;
    private static AutoCloseable validatorFactory;

    @BeforeAll
    static void setUpValidator() {
        var factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
        validatorFactory = factory::close;
    }

    @AfterAll
    static void closeValidatorFactory() throws Exception {
        validatorFactory.close();
    }

    @Test
    void rejectsBlankOptionalTextAndInvalidStepContent() {
        var request = new UpdateTestCaseAndChildrenRequest(
                "Caso válido",
                "   ",
                null,
                List.of(new UpdateTestCaseAndChildrenRequest.TestStepUpdateRequest(
                        null,
                        1,
                        "curta",
                        "          "
                ))
        );

        var violations = validator.validate(request);

        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("objective")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("steps[0].action")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("steps[0].expectedResult")));
    }

    @Test
    void acceptsNullOptionalTextAndValidStepContent() {
        var request = new UpdateTestCaseAndChildrenRequest(
                "Caso válido",
                null,
                null,
                List.of(new UpdateTestCaseAndChildrenRequest.TestStepUpdateRequest(
                        null,
                        1,
                        "Executar uma ação",
                        "Resultado esperado"
                ))
        );

        assertFalse(validator.validate(request).iterator().hasNext());
    }
}
