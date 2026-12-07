package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.testCase.input.UpdateTestCaseAndChildrenInput;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.TestObjectField;
import testflow.TestFlow.domain.testCase.UpdateTestObjCommand;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestObjectUpdatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepDeletedEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class UpdateTestCaseAndChildrenUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public UpdateTestCaseAndChildrenUseCase(
            TestCaseRepository testCaseRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    // Mantem a edicao do caso e de todos os passos na mesma transacao:
    // se alguma atualizacao falhar, nenhuma alteracao parcial deve ser confirmada.
    @Transactional
    public TestCaseOutput execute(UUID id, UpdateTestCaseAndChildrenInput input) {
        long startTime = System.nanoTime();
        TestCaseId testCaseId = new TestCaseId(id);
        TestCase testCase = testCaseRepository.findTestCaseById(testCaseId)
                .orElseThrow(() -> new EntityNotFoundException("TestCase", id));

        // A lista persistida e a referencia para validar que o request representa
        // exatamente os passos deste caso, mesmo quando a ordem enviada mudou.
        List<TestStep> currentSteps = testCaseRepository.findAllTestStepsByTestCaseId(testCaseId);
        // Indexa os passos pelo UUID para validar a lista enviada e recuperar cada valor atual,
        // independentemente da ordem em que os passos aparecem no request.
        Map<UUID, TestStep> currentStepsById = indexCurrentSteps(currentSteps);
        //Recebe 1 lista de 3 listas(novosSteps pra criar, Steps pra excluir, Steps pra manter ou atualizar)
        StepChanges stepChanges = validateStepSet(input.steps(), currentStepsById);
        validateStepOrders(input.steps());

        // Guarda somente alteracoes reais; os eventos sao publicados depois de
        // todas as persistencias terem sido aceitas dentro da transacao.
        List<PendingUpdate> updates = new ArrayList<>();
        //Tenta Atualizar NAME
        updateField(
                testCaseId.id(), TestCase.class, TestObjectField.NAME,
                testCase.getName(), input.name(), updates
        );
        //Tenta Atualizar OBJECTIVE
        updateField(
                testCaseId.id(), TestCase.class, TestObjectField.OBJECTIVE,
                testCase.getObjective(), input.objective(), updates
        );
        //Tenta Atualizar PRECONDITIONS
        updateField(
                testCaseId.id(), TestCase.class, TestObjectField.PRE_CONDITIONS,
                testCase.getPreconditions(), input.preconditions(), updates
        );

        // Cada passo é localizado pelo ID, nao pela posicao da lista, pois a lista recebida pode estar em uma ordem diferente da atual.
        for (var updatedStep : stepChanges.existingSteps) {
            TestStep currentStep = currentStepsById.get(updatedStep.id());
            //Tenta Atualizar a ACTION do TestStep atual da Iteração
            updateField(
                    updatedStep.id(), TestStep.class, TestObjectField.ACTION,
                    currentStep.getAction(), updatedStep.action(), updates
            );
            //Tenta Atualizar EXPECTED_RESULT do TestStep atual da Iteração
            updateField(
                    updatedStep.id(), TestStep.class, TestObjectField.EXPECTED_RESULT,
                    currentStep.getExpectedResult(), updatedStep.expectedResult(), updates
            );
            //Tenta Atualizar STEP do TestStep atual da Iteração
            updateField(
                    updatedStep.id(), TestStep.class, TestObjectField.STEP_ORDER,
                    Integer.toString(currentStep.getStepOrder()),
                    Integer.toString(updatedStep.stepOrder()),
                    updates
            );
        }

        //adiciona os novos Steps
        for (var newStep : stepChanges.newSteps) {
            TestStep createdStep = new TestStep(
                    testCaseId,
                    newStep.stepOrder(),
                    newStep.action(),
                    newStep.expectedResult()
            );
            testCaseRepository.saveTestStep(createdStep);
            long durationMs = (System.nanoTime() - startTime) / 1_000_000;
            eventPublisher.publishEvent(new TestStepCreatedEvent(
                    createdStep.getId(),
                    testCaseId,
                    durationMs
            ));
        }

        //Exclui os Steps, do banco, que foram excluidos pelo request
        for (var removedStep : stepChanges.removedIds) {
            TestStepId removedStepId = new TestStepId(removedStep);
            testCaseRepository.deleteTestStep(removedStepId);
            long durationMs = (System.nanoTime() - startTime) / 1_000_000;
            eventPublisher.publishEvent(new TestStepDeletedEvent(
                    removedStepId,
                    testCaseId,
                    durationMs
            ));
        }

        TestCase persistedTestCase = testCaseRepository.findTestCaseById(testCaseId)
                .orElseThrow(() -> new EntityNotFoundException("TestCase", id));

        List<TestStep> updatedSteps =
                testCaseRepository.findAllTestStepsByTestCaseId(testCaseId);

        TestCase updatedTestCase = new TestCase(
                persistedTestCase.getId(),
                persistedTestCase.getName(),
                persistedTestCase.getProjectId(),
                persistedTestCase.getFolderId(),
                persistedTestCase.getObjective(),
                persistedTestCase.getPreconditions(),
                updatedSteps
        );

        // O mesmo tempo total e associado aos eventos gerados por este envio da edicao.
        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        updates.forEach(update -> eventPublisher.publishEvent(new TestObjectUpdatedEvent(
                update.objectName(),
                update.id(),
                update.field(),
                update.objectType(),
                durationMs,
                update.oldValue(),
                update.newValue()
        )));

        return TestCaseOutput.from(updatedTestCase);
    }

    private Map<UUID, TestStep> indexCurrentSteps(List<TestStep> currentSteps) {
        Map<UUID, TestStep> stepsById = new HashMap<>();
        for (TestStep step : currentSteps) {
            // O mapa permite encontrar o estado anterior de cada passo em tempo constante.
            stepsById.put(step.getId().id(), step);
        }
        return stepsById;
    }

    private void validateStepOrders(List<UpdateTestCaseAndChildrenInput.TestStepInput> steps) {
        Set<Integer> orders = new HashSet<>();
        // Cada passo precisa ocupar uma posicao positiva e exclusiva.
        for (UpdateTestCaseAndChildrenInput.TestStepInput step : steps) {
            if (step.stepOrder() == null || step.stepOrder() < 1 || !orders.add(step.stepOrder())) {
                throw new InvalidTestObjectUpdateException(
                        "A ordem dos passos deve conter posições positivas e sem duplicatas."
                );
            }
        }
        // Exige uma sequencia sem lacunas (1..N), para manter uma ordenacao previsivel.
        for (int expectedOrder = 1; expectedOrder <= steps.size(); expectedOrder++) {
            //Verifica se o valor atual de "i(expectedOrder)" na iteração existe no Set de Orders
            //Se, por exemplo, expectedOrder chegar a 3 e o conjunto não contiver 3, a sequência está incompleta e lança a exceção
            if (!orders.contains(expectedOrder)) {
                throw new InvalidTestObjectUpdateException(
                        "A ordem dos passos deve ser contínua, começando em 1."
                );
            }
        }
    }

    private void updateField(
            UUID id,
            Class<?> objectType,
            TestObjectField field,
            String oldValue,
            String newValue,
            List<PendingUpdate> updates
    ) {
        // Evita gravacao e evento quando o valor enviado nao mudou.
        if (Objects.equals(oldValue, newValue)) {
            return;
        }
        //Verica se é um TestStep ou um TestCase
        String objectName = objectType == TestCase.class ? "TestCase" : "TestStep";
        //Cria o comando que
        UpdateTestObjCommand command = new UpdateTestObjCommand(id, objectType, field, newValue);
        if (!testCaseRepository.update(command)) {
            throw new EntityNotFoundException(objectName, id);
        }
        // Registra os valores antigo e novo para publicar o evento apos as atualizacoes.
        updates.add(new PendingUpdate(objectName, id, field, objectType, oldValue, newValue));
    }

    // Mantem o contexto de cada mudanca ate o momento de publicar seus eventos.
    private record PendingUpdate(
            String objectName,
            UUID id,
            TestObjectField field,
            Class<?> objectType,
            String oldValue,
            String newValue
    ) {
    }

    //Valida os TestSteps e registra as mudanças em Listas por tipo(add, remove, update/persist)
    private StepChanges validateStepSet(
            List<UpdateTestCaseAndChildrenInput.TestStepInput> requestedSteps,
            Map<UUID, TestStep> currentStepsById
    ) {
        if (requestedSteps == null) {
            throw new InvalidTestObjectUpdateException(
                    "A lista de passos deve ser informada."
            );
        }

        Set<UUID> requestedIds = new HashSet<>();
        List<UpdateTestCaseAndChildrenInput.TestStepInput> existingSteps = new ArrayList<>();
        List<UpdateTestCaseAndChildrenInput.TestStepInput> newSteps = new ArrayList<>();

        for (UpdateTestCaseAndChildrenInput.TestStepInput step : requestedSteps) {
            if (step == null) {
                throw new InvalidTestObjectUpdateException(
                        "A lista contém um passo inválido."
                );
            }

            // Sem ID significa que o passo será criado.
            if (step.id() == null) {
                newSteps.add(step);
                continue;
            }

            // IDs enviados precisam ser únicos e pertencer a este TestCase.
            if (!requestedIds.add(step.id())) {
                throw new InvalidTestObjectUpdateException(
                        "TestStepID : "+ step.id() +" está duplicados na lista."
                );
            }

            if (!currentStepsById.containsKey(step.id())) {
                throw new InvalidTestObjectUpdateException(
                        "Um dos passos informados não pertence a este TestCase."
                );
            }

            existingSteps.add(step);
        }

        // IDs atuais que não vieram na lista final serão removidos.
        Set<UUID> removedTestStepIds = new HashSet<>(currentStepsById.keySet());
        removedTestStepIds.removeAll(requestedIds);

        return new StepChanges(existingSteps, newSteps, removedTestStepIds);
    }

    private record StepChanges(
            List<UpdateTestCaseAndChildrenInput.TestStepInput> existingSteps,
            List<UpdateTestCaseAndChildrenInput.TestStepInput> newSteps,
            Set<UUID> removedIds
    ) {}

}
