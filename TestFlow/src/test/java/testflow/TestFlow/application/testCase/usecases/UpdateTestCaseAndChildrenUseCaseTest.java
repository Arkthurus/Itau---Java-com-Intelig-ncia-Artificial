package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.application.testCase.input.UpdateTestCaseAndChildrenInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.TestObjectField;
import testflow.TestFlow.domain.testCase.UpdateTestObjCommand;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestObjectUpdatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepDeletedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UpdateTestCaseAndChildrenUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private UpdateTestCaseAndChildrenUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new UpdateTestCaseAndChildrenUseCase(testCaseRepository, eventPublisher);
    }

    @Test
    void updatesCaseAndAllStepsIncludingTheirOrder() {
        UUID caseId = UUID.randomUUID();
        UUID firstStepId = UUID.randomUUID();
        UUID secondStepId = UUID.randomUUID();
        TestCase testCase = new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                "Objetivo original",
                "Precondições originais",
                List.of()
        );
        TestStep firstStep = step(firstStepId, caseId, 1, "Ação original número um", "Resultado original um");
        TestStep secondStep = step(secondStepId, caseId, 2, "Ação original número dois", "Resultado original dois");
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(firstStep, secondStep));
        when(testCaseRepository.update(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        useCase.execute(caseId, new UpdateTestCaseAndChildrenInput(
                "Caso atualizado",
                "Objetivo atualizado",
                null,
                List.of(
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                secondStepId, 1, "Ação original número dois", "Resultado original dois"
                        ),
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                firstStepId, 2, "Ação atualizada número um", "Resultado original um"
                        )
                )
        ));

        verify(testCaseRepository).update(new UpdateTestObjCommand(
                caseId, TestCase.class, TestObjectField.NAME, "Caso atualizado"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                caseId, TestCase.class, TestObjectField.OBJECTIVE, "Objetivo atualizado"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                secondStepId, TestStep.class, TestObjectField.STEP_ORDER, "1"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                firstStepId, TestStep.class, TestObjectField.STEP_ORDER, "2"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                firstStepId, TestStep.class, TestObjectField.ACTION, "Ação atualizada número um"
        ));
        verify(eventPublisher, org.mockito.Mockito.atLeastOnce()).publishEvent(
                argThat((Object event) -> event instanceof TestObjectUpdatedEvent)
        );
    }

    @Test
    void allowsEmptyStepListAndDeletesAllExistingSteps() {
        UUID caseId = UUID.randomUUID();
        UUID existingStepId = UUID.randomUUID();
        TestCase testCase = new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                null,
                null,
                List.of()
        );
        TestStep existingStep = step(
                existingStepId, caseId, 1, "Ação original número um", "Resultado original um"
        );
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(existingStep));
        when(testCaseRepository.update(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput("Caso atualizado", null, null, List.of())
        );

        verify(testCaseRepository).deleteTestStep(new TestStepId(existingStepId));
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestStepDeletedEvent deletedEvent
                        && deletedEvent.testStepId().equals(new TestStepId(existingStepId))
                        && deletedEvent.testCaseId().equals(new TestCaseId(caseId))
        ));
    }

    @Test
    void createsMultipleStepsWithoutIds() {
        UUID caseId = UUID.randomUUID();
        TestCase testCase = new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                null,
                null,
                List.of()
        );
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of());

        useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput(
                        "Caso original",
                        null,
                        null,
                        List.of(
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        null, 1, "Nova ação número um", "Novo resultado número um"
                                ),
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        null, 2, "Nova ação número dois", "Novo resultado número dois"
                                )
                        )
                )
        );

        verify(testCaseRepository).saveTestStep(org.mockito.ArgumentMatchers.argThat(savedStep ->
                savedStep.getTestCaseId().equals(new TestCaseId(caseId))
                        && savedStep.getStepOrder() == 1
                        && savedStep.getAction().equals("Nova ação número um")
        ));
        verify(testCaseRepository).saveTestStep(org.mockito.ArgumentMatchers.argThat(savedStep ->
                savedStep.getTestCaseId().equals(new TestCaseId(caseId))
                        && savedStep.getStepOrder() == 2
                        && savedStep.getAction().equals("Nova ação número dois")
        ));
        verify(eventPublisher, times(2)).publishEvent(
                argThat((Object event) -> event instanceof TestStepCreatedEvent)
        );
        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deletesExistingStepsOmittedFromFinalList() {
        UUID caseId = UUID.randomUUID();
        UUID omittedStepId = UUID.randomUUID();
        UUID retainedStepId = UUID.randomUUID();
        TestCase testCase = new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                null,
                null,
                List.of()
        );
        TestStep omittedStep = step(
                omittedStepId, caseId, 1, "Ação original número um", "Resultado original um"
        );
        TestStep retainedStep = step(
                retainedStepId, caseId, 2, "Ação original número dois", "Resultado original dois"
        );
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(omittedStep, retainedStep));
        when(testCaseRepository.update(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput(
                        "Caso original",
                        null,
                        null,
                        List.of(new UpdateTestCaseAndChildrenInput.TestStepInput(
                                retainedStepId,
                                1,
                                retainedStep.getAction(),
                                retainedStep.getExpectedResult()
                        ))
                )
        );

        verify(testCaseRepository).deleteTestStep(new TestStepId(omittedStepId));
        verify(testCaseRepository, never()).deleteTestStep(new TestStepId(retainedStepId));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                retainedStepId, TestStep.class, TestObjectField.STEP_ORDER, "1"
        ));
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestStepDeletedEvent deletedEvent
                        && deletedEvent.testStepId().equals(new TestStepId(omittedStepId))
        ));
    }

    @Test
    void rejectsDuplicateStepOrdersBeforeUpdatingAnything() {
        UUID caseId = UUID.randomUUID();
        UUID firstStepId = UUID.randomUUID();
        UUID secondStepId = UUID.randomUUID();
        TestCase testCase = new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                null,
                null,
                List.of()
        );
        TestStep firstStep = step(firstStepId, caseId, 1, "Ação original número um", "Resultado original um");
        TestStep secondStep = step(secondStepId, caseId, 2, "Ação original número dois", "Resultado original dois");
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(firstStep, secondStep));

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput(
                        "Caso atualizado",
                        null,
                        null,
                        List.of(
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        firstStepId, 1, firstStep.getAction(), firstStep.getExpectedResult()
                                ),
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        secondStepId, 1, secondStep.getAction(), secondStep.getExpectedResult()
                                )
                        )
                )
        ));

        verify(testCaseRepository, never()).update(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDuplicateStepIdsBeforeUpdatingAnything() {
        UUID caseId = UUID.randomUUID();
        UUID stepId = UUID.randomUUID();
        TestCase testCase = testCase(caseId);
        TestStep existingStep = step(stepId, caseId, 1, "Ação original número um", "Resultado original um");
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(existingStep));

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput(
                        "Caso original",
                        null,
                        null,
                        List.of(
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        stepId, 1, existingStep.getAction(), existingStep.getExpectedResult()
                                ),
                                new UpdateTestCaseAndChildrenInput.TestStepInput(
                                        stepId, 2, existingStep.getAction(), existingStep.getExpectedResult()
                                )
                        )
                )
        ));

        verify(testCaseRepository, never()).update(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void rejectsStepIdThatBelongsToAnotherTestCaseBeforeUpdatingAnything() {
        UUID caseId = UUID.randomUUID();
        UUID foreignStepId = UUID.randomUUID();
        TestCase testCase = testCase(caseId);
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId))).thenReturn(List.of());

        assertThrows(InvalidTestObjectUpdateException.class, () -> useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput(
                        "Caso atualizado",
                        null,
                        null,
                        List.of(new UpdateTestCaseAndChildrenInput.TestStepInput(
                                foreignStepId, 1, "Ação válida de teste", "Resultado válido de teste"
                        ))
                )
        ));

        verify(testCaseRepository, never()).update(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).deleteTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void appliesUpdatesCreationsAndDeletionsInOneRequestedChangeSet() {
        UUID caseId = UUID.randomUUID();
        UUID retainedStepId = UUID.randomUUID();
        UUID removedStepId = UUID.randomUUID();
        TestCase testCase = testCase(caseId);
        TestStep retainedStep = step(
                retainedStepId, caseId, 1, "Ação original número um", "Resultado original um"
        );
        TestStep removedStep = step(
                removedStepId, caseId, 2, "Ação original número dois", "Resultado original dois"
        );
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.of(testCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(caseId)))
                .thenReturn(List.of(retainedStep, removedStep));
        when(testCaseRepository.update(org.mockito.ArgumentMatchers.any())).thenReturn(true);

        useCase.execute(caseId, new UpdateTestCaseAndChildrenInput(
                "Caso editado",
                "Objetivo editado",
                null,
                List.of(
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                retainedStepId, 1, "Ação alterada número um", retainedStep.getExpectedResult()
                        ),
                        new UpdateTestCaseAndChildrenInput.TestStepInput(
                                null, 2, "Nova ação número dois", "Novo resultado número dois"
                        )
                )
        ));

        verify(testCaseRepository).update(new UpdateTestObjCommand(
                caseId, TestCase.class, TestObjectField.NAME, "Caso editado"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                caseId, TestCase.class, TestObjectField.OBJECTIVE, "Objetivo editado"
        ));
        verify(testCaseRepository).update(new UpdateTestObjCommand(
                retainedStepId, TestStep.class, TestObjectField.ACTION, "Ação alterada número um"
        ));
        verify(testCaseRepository).saveTestStep(org.mockito.ArgumentMatchers.argThat(created ->
                created.getTestCaseId().equals(new TestCaseId(caseId))
                        && created.getStepOrder() == 2
                        && created.getAction().equals("Nova ação número dois")
        ));
        verify(testCaseRepository).deleteTestStep(new TestStepId(removedStepId));
        verify(eventPublisher).publishEvent(argThat((Object event) -> event instanceof TestStepCreatedEvent));
        verify(eventPublisher).publishEvent(argThat((Object event) -> event instanceof TestStepDeletedEvent));
    }

    @Test
    void reportsMissingTestCase() {
        UUID caseId = UUID.randomUUID();
        when(testCaseRepository.findTestCaseById(new TestCaseId(caseId))).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(
                caseId,
                new UpdateTestCaseAndChildrenInput("Caso atualizado", null, null, List.of())
        ));

        verify(testCaseRepository, never()).findAllTestStepsByTestCaseId(org.mockito.ArgumentMatchers.any());
    }

    private static TestStep step(
            UUID stepId,
            UUID caseId,
            int order,
            String action,
            String expectedResult
    ) {
        return new TestStep(
                new TestStepId(stepId),
                new TestCaseId(caseId),
                order,
                action,
                expectedResult
        );
    }

    private static TestCase testCase(UUID caseId) {
        return new TestCase(
                new TestCaseId(caseId),
                "Caso original",
                new ProjectId(),
                new FolderId(),
                null,
                null,
                List.of()
        );
    }
}
