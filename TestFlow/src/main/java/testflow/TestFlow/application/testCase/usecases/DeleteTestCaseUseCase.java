package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseDeletedEvent;

import java.util.UUID;

@Service
public class DeleteTestCaseUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public DeleteTestCaseUseCase(
            TestCaseRepository testCaseRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void execute(UUID id) {
        long startTime = System.nanoTime();
        TestCaseId testCaseId = new TestCaseId(id);
        if (testCaseRepository.findTestCaseById(testCaseId).isEmpty()) {
            throw new EntityNotFoundException("TestCase", id);
        }

        testCaseRepository.deleteTestCase(testCaseId);

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCaseDeletedEvent(testCaseId, durationMs));
    }
}
