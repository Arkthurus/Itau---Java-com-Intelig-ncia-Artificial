package testflow.TestFlow.application.testCase.testStep.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateTestStepUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private CreateTestStepUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new CreateTestStepUseCase(testCaseRepository, eventPublisher);
    }

    @Test
    void createsFirstStepWithOrderOneAndPublishesEvent() {
        UUID testCaseUuid = UUID.randomUUID();
        TestCaseId testCaseId = new TestCaseId(testCaseUuid);
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(testCase(testCaseId)));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of());

        useCase.execute(testCaseUuid, input());

        verify(testCaseRepository).saveTestStep(argThat(step ->
                step.getTestCaseId().equals(testCaseId)
                        && step.getStepOrder() == 1
                        && step.getAction().equals("Executar ação inicial")
                        && step.getExpectedResult().equals("Resultado inicial esperado")
        ));
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestStepCreatedEvent createdEvent
                        && createdEvent.testCaseId().equals(testCaseId)
                        && createdEvent.durationMs() >= 0
        ));
    }

    @Test
    void createsNextStepAfterContinuousExistingSteps() {
        UUID testCaseUuid = UUID.randomUUID();
        TestCaseId testCaseId = new TestCaseId(testCaseUuid);
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(testCase(testCaseId)));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of(
                step(testCaseId, 1),
                step(testCaseId, 2)
        ));

        useCase.execute(testCaseUuid, input());

        verify(testCaseRepository).saveTestStep(argThat(step ->
                step.getTestCaseId().equals(testCaseId) && step.getStepOrder() == 3
        ));
        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.any(TestStepCreatedEvent.class));
    }

    @Test
    void rejectsDuplicateExistingOrdersWithoutSavingOrPublishing() {
        UUID testCaseUuid = UUID.randomUUID();
        TestCaseId testCaseId = new TestCaseId(testCaseUuid);
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(testCase(testCaseId)));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of(
                step(testCaseId, 1),
                step(testCaseId, 1)
        ));

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(testCaseUuid, input()));

        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void rejectsNonContinuousExistingOrdersWithoutSavingOrPublishing() {
        UUID testCaseUuid = UUID.randomUUID();
        TestCaseId testCaseId = new TestCaseId(testCaseUuid);
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(testCase(testCaseId)));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of(
                step(testCaseId, 1),
                step(testCaseId, 3)
        ));

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(testCaseUuid, input()));

        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void reportsMissingTestCaseWithoutLoadingSteps() {
        UUID testCaseUuid = UUID.randomUUID();
        when(testCaseRepository.findTestCaseById(new TestCaseId(testCaseUuid)))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(testCaseUuid, input()));

        verify(testCaseRepository, never()).findAllTestStepsByTestCaseId(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    private static CreateTestStepInput input() {
        return new CreateTestStepInput(null, "Executar ação inicial", "Resultado inicial esperado");
    }

    private static TestCase testCase(TestCaseId id) {
        return new TestCase(id, "Caso de teste", new ProjectId(), new FolderId(), null, null, List.of());
    }

    private static TestStep step(TestCaseId testCaseId, int order) {
        return new TestStep(
                new TestStepId(),
                testCaseId,
                order,
                "Ação existente número " + order,
                "Resultado existente número " + order
        );
    }
}
