package testflow.TestFlow.application.testCase.testStep.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.TestObjectField;
import testflow.TestFlow.domain.testCase.UpdateTestObjCommand;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepDoesNotBelongToTestCaseException;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestObjectUpdatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepDeletedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeleteTestStepUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private DeleteTestStepUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new DeleteTestStepUseCase(testCaseRepository, eventPublisher);
    }

    @Test
    void deletesStepAndShiftsLaterStepsToKeepOrderContinuous() {
        UUID caseUuid = UUID.randomUUID();
        UUID stepUuid = UUID.randomUUID();
        TestCaseId caseId = new TestCaseId(caseUuid);
        TestStepId stepId = new TestStepId(stepUuid);
        TestStep stepToDelete = step(stepUuid, caseId, 2);
        TestStep laterStep = step(UUID.randomUUID(), caseId, 3);
        when(testCaseRepository.findTestCaseById(caseId)).thenReturn(Optional.of(testCase(caseId)));
        when(testCaseRepository.findTestStepById(stepId)).thenReturn(Optional.of(stepToDelete));
        when(testCaseRepository.findAllTestStepsByTestCaseId(caseId))
                .thenReturn(List.of(step(caseId, 1), stepToDelete, laterStep));
        when(testCaseRepository.update(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        useCase.execute(caseUuid, stepUuid);

        verify(testCaseRepository).deleteTestStep(stepId);
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                laterStep.getId().id(),
                TestStep.class,
                TestObjectField.STEP_ORDER,
                "2"
        ));
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestObjectUpdatedEvent updatedEvent
                        && updatedEvent.id().equals(laterStep.getId().id())
                        && updatedEvent.updatedField() == TestObjectField.STEP_ORDER
                        && updatedEvent.oldFieldValue().equals("3")
                        && updatedEvent.newFieldValue().equals("2")
        ));
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestStepDeletedEvent deletedEvent
                        && deletedEvent.testStepId().equals(stepId)
                        && deletedEvent.testCaseId().equals(caseId)
        ));
    }

    @Test
    void reportsMissingTestCaseWithoutLookingUpStep() {
        UUID caseUuid = UUID.randomUUID();
        UUID stepUuid = UUID.randomUUID();
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseUuid))).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(caseUuid, stepUuid));

        verify(testCaseRepository, never()).findTestStepById(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void reportsMissingTestStepWithoutDeleting() {
        UUID caseUuid = UUID.randomUUID();
        UUID stepUuid = UUID.randomUUID();
        TestCaseId caseId = new TestCaseId(caseUuid);
        TestStepId stepId = new TestStepId(stepUuid);
        when(testCaseRepository.findTestCaseById(caseId)).thenReturn(Optional.of(testCase(caseId)));
        when(testCaseRepository.findTestStepById(stepId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(caseUuid, stepUuid));

        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void rejectsStepBelongingToDifferentTestCase() {
        UUID caseUuid = UUID.randomUUID();
        UUID stepUuid = UUID.randomUUID();
        TestCaseId caseId = new TestCaseId(caseUuid);
        TestStepId stepId = new TestStepId(stepUuid);
        when(testCaseRepository.findTestCaseById(caseId)).thenReturn(Optional.of(testCase(caseId)));
        when(testCaseRepository.findTestStepById(stepId))
                .thenReturn(Optional.of(step(stepUuid, new TestCaseId(), 1)));

        assertThrows(
                TestStepDoesNotBelongToTestCaseException.class,
                () -> useCase.execute(caseUuid, stepUuid)
        );

        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    private static TestCase testCase(TestCaseId id) {
        return new TestCase(id, "Caso", new ProjectId(), new FolderId(), null, null, List.of());
    }

    private static TestStep step(TestCaseId caseId, int order) {
        return step(UUID.randomUUID(), caseId, order);
    }

    private static TestStep step(UUID stepUuid, TestCaseId caseId, int order) {
        return new TestStep(
                new TestStepId(stepUuid),
                caseId,
                order,
                "Ação de teste número " + order,
                "Resultado de teste número " + order
        );
    }
}
