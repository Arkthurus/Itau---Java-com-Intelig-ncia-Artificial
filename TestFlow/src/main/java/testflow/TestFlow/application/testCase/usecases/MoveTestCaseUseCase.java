package testflow.TestFlow.application.testCase.usecases;

import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.domain.testCase.TestCaseRepository;

@Service
public class MoveTestCaseUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public MoveTestCaseUseCase(TestCaseRepository testCaseRepository, ApplicationEventPublisher eventPublisher) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TestCaseOutput execute (){return null;}
}
