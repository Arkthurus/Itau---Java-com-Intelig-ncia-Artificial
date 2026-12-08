package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.application.testCase.output.TestCaseSummaryOutput;
import testflow.TestFlow.domain.EntityDoesNotBelongToProjectException;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.Project;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCasesListedEvent;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FindAllTestCasesByFolderIdUseCaseTest {
    private TestCaseRepository testCaseRepository;
    private FolderRepository folderRepository;
    private ProjectRepository projectRepository;
    private ApplicationEventPublisher eventPublisher;
    private FindAllTestCasesByFolderIdUseCase useCase;

    private ProjectId projectId;
    private FolderId folderId;
    private Folder folder;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        folderRepository = mock(FolderRepository.class);
        projectRepository = mock(ProjectRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new FindAllTestCasesByFolderIdUseCase(
                testCaseRepository,
                folderRepository,
                projectRepository,
                eventPublisher
        );

        projectId = new ProjectId();
        folderId = new FolderId();
        folder = new Folder(folderId, "Pasta de testes", projectId, null);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(mock(Project.class)));
        when(folderRepository.findById(folderId)).thenReturn(Optional.of(folder));
    }

    @Test
    void returnsTestCaseSummariesAndPublishesCountAndDuration() {
        TestCase first = testCase("Login válido");
        TestCase second = testCase("Login inválido");
        when(testCaseRepository.findAllTestCasesByFolderId(folderId))
                .thenReturn(List.of(first, second));

        List<TestCaseSummaryOutput> output = useCase.execute(projectId, folderId);

        assertEquals(List.of(
                new TestCaseSummaryOutput(first.getId().id().toString(), first.getName()),
                new TestCaseSummaryOutput(second.getId().id().toString(), second.getName())
        ), output);
        verify(testCaseRepository).findAllTestCasesByFolderId(folderId);

        ArgumentCaptor<TestCasesListedEvent> eventCaptor =
                ArgumentCaptor.forClass(TestCasesListedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(2, eventCaptor.getValue().count());
        org.junit.jupiter.api.Assertions.assertTrue(eventCaptor.getValue().durationMs() >= 0);
    }

    @Test
    void returnsEmptyListAndPublishesZeroCountWhenFolderHasNoTestCases() {
        when(testCaseRepository.findAllTestCasesByFolderId(folderId)).thenReturn(List.of());

        List<TestCaseSummaryOutput> output = useCase.execute(projectId, folderId);

        assertEquals(List.of(), output);
        ArgumentCaptor<TestCasesListedEvent> eventCaptor =
                ArgumentCaptor.forClass(TestCasesListedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals(0, eventCaptor.getValue().count());
        assertTrue(eventCaptor.getValue().durationMs() >= 0);
    }

    @Test
    void throwsWhenProjectDoesNotExist() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(projectId, folderId));

        verify(folderRepository, never()).findById(any());
        verify(testCaseRepository, never()).findAllTestCasesByFolderId(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void throwsWhenFolderDoesNotExist() {
        when(folderRepository.findById(folderId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(projectId, folderId));

        verify(testCaseRepository, never()).findAllTestCasesByFolderId(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void throwsWhenFolderBelongsToAnotherProject() {
        Folder folderInAnotherProject = new Folder(folderId, "Pasta de testes", new ProjectId(), null);
        when(folderRepository.findById(folderId)).thenReturn(Optional.of(folderInAnotherProject));

        assertThrows(
                EntityDoesNotBelongToProjectException.class,
                () -> useCase.execute(projectId, folderId)
        );

        verify(testCaseRepository, never()).findAllTestCasesByFolderId(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    private TestCase testCase(String name) {
        return new TestCase(
                new TestCaseId(),
                name,
                projectId,
                folderId,
                null,
                null,
                List.of()
        );
    }
}
