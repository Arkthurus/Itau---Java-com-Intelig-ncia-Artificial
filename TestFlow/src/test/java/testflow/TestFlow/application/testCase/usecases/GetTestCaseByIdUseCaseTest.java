package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseViewedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetTestCaseByIdUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private GetTestCaseByIdUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new GetTestCaseByIdUseCase(testCaseRepository, eventPublisher);
    }

    @Test
    void returnsTestCaseWithStepsInOrderAndPublishesViewedEvent() {
        TestCaseId testCaseId = new TestCaseId();
        TestCase testCase = testCase(testCaseId);
        TestStep secondStep = step(testCaseId, 2, "Ação do segundo passo", "Resultado do segundo passo");
        TestStep firstStep = step(testCaseId, 1, "Ação do primeiro passo", "Resultado do primeiro passo");
        when(testCaseRepository.findTestCaseById(testCaseId)).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId))
                .thenReturn(List.of(secondStep, firstStep));

        TestCaseOutput output = useCase.execute(testCaseId);

        assertEquals(testCaseId.id().toString(), output.id());
        assertEquals(testCase.getProjectId().id().toString(), output.projectId());
        assertEquals(testCase.getFolderId().id().toString(), output.folderId());
        assertEquals(testCase.getName(), output.name());
        assertEquals(testCase.getObjective(), output.objective());
        assertEquals(testCase.getPreconditions(), output.preconditions());
        assertEquals(2, output.steps().size());
        assertEquals(1, output.steps().get(0).stepOrder());
        assertEquals("Ação do primeiro passo", output.steps().get(0).action());
        assertEquals(2, output.steps().get(1).stepOrder());
        assertEquals("Ação do segundo passo", output.steps().get(1).action());

        var eventCaptor = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertInstanceOf(TestCaseViewedEvent.class, eventCaptor.getValue());
        assertEquals(testCaseId,
                ((TestCaseViewedEvent) eventCaptor.getValue()).testCaseId());
    }

    @Test
    void returnsTestCaseWithEmptyStepsWhenItHasNoSteps() {
        TestCaseId testCaseId = new TestCaseId();
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(testCase(testCaseId)));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of());

        TestCaseOutput output = useCase.execute(testCaseId);

        assertEquals(List.of(), output.steps());
        verify(eventPublisher).publishEvent(any(TestCaseViewedEvent.class));
    }

    @Test
    void throwsWhenTestCaseDoesNotExist() {
        TestCaseId testCaseId = new TestCaseId(UUID.randomUUID());
        when(testCaseRepository.findTestCaseById(testCaseId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(testCaseId));

        verify(testCaseRepository, never()).findAllTestStepsByTestCaseId(testCaseId);
        verify(eventPublisher, never()).publishEvent(any());
    }

    private static TestCase testCase(TestCaseId testCaseId) {
        return new TestCase(
                testCaseId,
                "Caso consultado",
                new ProjectId(),
                new FolderId(),
                "Objetivo do caso",
                "Pré-condições do caso",
                List.of()
        );
    }

    private static TestStep step(
            TestCaseId testCaseId,
            int order,
            String action,
            String expectedResult
    ) {
        return new TestStep(
                new TestStepId(UUID.randomUUID()),
                testCaseId,
                order,
                action,
                expectedResult
        );
    }
}
