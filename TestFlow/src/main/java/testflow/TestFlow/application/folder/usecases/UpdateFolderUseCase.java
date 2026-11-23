package testflow.TestFlow.application.folder.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.folder.input.UpdateFolderInput;
import testflow.TestFlow.application.folder.output.FolderOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.infrastructure.event.folder.FolderUpdatedEvent;

@Service
public class UpdateFolderUseCase {
    private final FolderRepository folderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public UpdateFolderUseCase(FolderRepository folderRepository, ApplicationEventPublisher eventPublisher) {
        this.folderRepository = folderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FolderOutput execute (ProjectId projectId, FolderId id, UpdateFolderInput input){
        long start = System.nanoTime();

        Folder folder = folderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pasta", id));
        if (!folder.getProjectId().equals(projectId)) {
            throw new EntityNotFoundException("Projeto", id);
        }

        String oldName = folder.getName();

        var parentFolderId = folder.getParentFolderId() != null
                                  ? folder.getParentFolderId().id().toString()
                                  : null;

        if (!folderRepository.updateName(id, input.name())) {
            throw new EntityNotFoundException("Pasta", id);
        }

        long duration = (System.nanoTime() - start) / 1_000_000;

        FolderOutput updatedFolder = new FolderOutput(
                id.id().toString(),
                input.name(),
                folder.getProjectId().id().toString(),
                parentFolderId
        );
        eventPublisher.publishEvent(new FolderUpdatedEvent(
                id,
                folder.getProjectId(),
                folder.getParentFolderId(),
                duration,
                input.name(),
                oldName
        ));

        return updatedFolder;
    }
}
