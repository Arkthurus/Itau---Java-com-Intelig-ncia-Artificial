package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseDeletedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeleteTestCaseUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private DeleteTestCaseUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new DeleteTestCaseUseCase(testCaseRepository, eventPublisher);
    }

    @Test
    void deletesExistingTestCaseAndPublishesEvent() {
        UUID uuid = UUID.randomUUID();
        TestCaseId id = new TestCaseId(uuid);
        when(testCaseRepository.findTestCaseById(id)).thenReturn(Optional.of(
                new TestCase(
                        id,
                        "Caso de teste",
                        new ProjectId(),
                        new FolderId(),
                        null,
                        null,
                        List.of()
                )
        ));

        useCase.execute(uuid);

        verify(testCaseRepository).deleteTestCase(id);
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestCaseDeletedEvent deletedEvent
                        && deletedEvent.testCaseId().equals(id)
                        && deletedEvent.durationMs() >= 0
        ));
    }

    @Test
    void reportsMissingTestCaseWithoutDeletingOrPublishing() {
        UUID uuid = UUID.randomUUID();
        TestCaseId id = new TestCaseId(uuid);
        when(testCaseRepository.findTestCaseById(id)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(uuid));

        verify(testCaseRepository, never()).deleteTestCase(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }
}
