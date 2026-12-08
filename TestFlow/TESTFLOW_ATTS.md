# TestFlow --- Documento de Arquitetura e Regras de Negócio

**Versão:** 1.2\
**Atualização:** 09/11/2026\
**Objetivo:** manter o contexto arquitetural, as decisões de negócio e o
andamento da implementação do TestFlow para continuidade do
desenvolvimento em outras sessões ou ferramentas.

------------------------------------------------------------------------

## 1. Visão geral

O TestFlow é uma aplicação para organizar, documentar e executar casos
de teste de software.

A aplicação permitirá: - Organizar testes por projetos, pastas e
subpastas. - Cadastrar casos de teste e seus passos. - Registrar
diferentes execuções de um mesmo caso de teste. - Registrar resultados
reais e evidências (imagens) por passo executado. - Preservar o
histórico de execuções. - Gerar relatórios/PDFs das execuções
futuramente.

Uma execução não substitui a anterior: um mesmo `TestCase` poderá
possuir várias `TestCaseExecution`.

## 2. Tecnologias

Tecnologias utilizadas ou planejadas no projeto: - Java 25 - Spring Boot
4.1.1 - Gradle - Spring Web - Spring Data JPA - Spring Data REST / HAL
Explorer - PostgreSQL 17 - Docker Engine via Docker Compose (ambiente de
desenvolvimento) - Spring Validation - Spring REST Docs - Spring Boot
Actuator

A aplicação utiliza Hibernate/JPA para persistência e
criação/atualização do schema, conforme configuração do projeto.

## 3. Organização arquitetural

A arquitetura separa regras de negócio, casos de uso, persistência e
interface HTTP.

Estrutura conceitual atual:

``` text
src/main/java/
├── domain/
│   ├── project/
│   ├── folder/
│   └── testCase/
│       ├── testStep/
│       └── testExecution/
│           └── testStepExecution/
├── application/
│   ├── project/
│   │   ├── input/
│   │   ├── output/
│   │   └── usecases/
│   └── folder/
│       ├── input/
│       ├── output/
│       └── usecases/
├── infrastructure/
│   ├── entity/
│   │   ├── project/
│   │   └── folder/
│   ├── repository/
│   │   ├── project/
│   │   └── folder/
│   └── event/
│       ├── project/
│       └── folder/
└── http/
    ├── project/
    │   ├── controller/
    │   ├── request/
    │   └── response/
    ├── folder/
    │   ├── controller/
    │   ├── request/
    │   └── response/
    └── testcase/
        ├── controller/
        ├── request/
        ├── response/
        ├── teststep/
        │   ├── request/
        │   └── response/
        └── testexecution/
            ├── controller/
            ├── request/
            ├── response/
            └── teststepexecution/
                ├── request/
                └── response/
```

A estrutura é uma referência conceitual e pode evoluir conforme a
implementação.

### Responsabilidades

-   **domain:** modelos de domínio, IDs, interfaces de repositório,
    exceções e regras de negócio.
-   **application:** casos de uso, inputs e outputs.
-   **infrastructure:** entidades JPA, repositórios Spring Data,
    implementações das interfaces de domínio, mappers e eventos.
-   **http:** controllers e DTOs de entrada/saída HTTP.

O domínio deve continuar independente de entidades JPA e de detalhes do
Spring.

## 4. Modelo de domínio e regras de negócio

### 4.1 Hierarquia Project \> Folder \> Folder

-   Um `Project` pode possuir várias `Folder`.
-   Toda `Folder` pertence obrigatoriamente a exatamente um `Project`.
-   Uma `Folder` pode possuir uma pasta pai (`parentFolderId`).
-   `parentFolderId == null` representa uma pasta raiz, diretamente
    vinculada ao projeto.
-   Subpastas são representadas pela mesma entidade `Folder`,
    relacionadas recursivamente por `parentFolderId`.
-   Uma pasta filha deve pertencer ao mesmo projeto da pasta pai.
-   A validação de consistência entre o projeto da pasta filha e o da
    pasta pai é responsabilidade da camada de aplicação/Use Case.
-   Um `TestCase` obrigatoriamente pertence a uma `Folder`; não haverá
    `TestCase` diretamente na raiz do projeto.

### 4.2 Nomes de pastas

Decisão tomada em 05/11/2026: - Pastas podem ter nomes repetidos entre
projetos diferentes. - Pastas também podem ter nomes repetidos dentro do
mesmo projeto, inclusive no mesmo nível hierárquico. - A identificação
de uma pasta é feita pelo seu ID, não pelo nome. - Portanto, a coluna
`name` de `FolderEntity` não deve ter unicidade global
(`unique = true`).

### 4.3 Movimentação de pastas --- regras futuras

Ao implementar movimentação: - Deve ser possível mover uma pasta para a
raiz do projeto (`parentFolderId = null`). - A pasta não pode ser movida
para dentro dela mesma. - A pasta não pode ser movida para dentro de uma
de suas descendentes. - A nova pasta pai, se informada, deve pertencer
ao mesmo projeto. - Uma movimentação não pode quebrar a regra de que
todas as pastas da hierarquia pertencem ao mesmo projeto.

Essas regras serão implementadas principalmente em um futuro
`MoveFolderUseCase`.

## 5. Modelo de casos de teste e execuções

-   `TestCase` representa a definição de um cenário de teste e pertence
    a exatamente uma `Folder`. Seu escopo de projeto é armazenado nele;
    entidades abaixo dele não duplicam `projectId` ou `folderId`.
-   `TestCase`, `TestStep`, `TestCaseExecution` e `TestStepExecution`
    possuem identificadores próprios e únicos. A identidade própria de
    `TestStep` não o torna independente do agregado `TestCase`.
-   Um `TestCase` possui título, objetivo e pré-condições, além de uma
    lista ordenada de `TestStep`. O objetivo e as pré-condições são
    opcionais; cada passo exige ação e resultado esperado.
-   Depois de finalizar a criação de um `TestCase`, o usuário pode
    escolher entre gerar uma execução ou editar o caso. A opção de editar
    libera a alteração do título, objetivo, pré-condições e `TestStep`s;
    essas alterações modificam a definição do caso, não execuções já
    iniciadas.
-   `TestStep` pertence ao agregado `TestCase`: tem identidade própria,
    mas é criado, alterado, reordenado e excluído por operações do
    `TestCase`, nunca isoladamente.
-   `TestCaseExecution` representa uma execução específica de um
    `TestCase`. Um caso pode ter várias execuções, preservando o
    histórico.
-   Ao iniciar uma execução, o sistema cria e persiste
    `TestCaseExecution` com `executionStatus = IN_PROGRESS` e um
    snapshot dos dados do caso de teste, incluindo título, textos e
    passos. Na tela de execução, os dados copiados do `TestCase` e dos
    `TestStep`s são somente para leitura; não podem ser editados nessa
    tela. Eles não mudam quando a definição original é editada.
-   Cada passo copiado é um `TestStepExecution` com identidade própria
    e cópia da ordem, ação e resultado esperado do `TestStep` original.
    Ele também armazena o resultado observado, o status do passo e
    anexos opcionais. O vínculo com o passo original é opcional; a cópia
    não depende da existência posterior desse passo.
-   Anexos/imagens pertencem ao `TestStepExecution`, nunca ao
    `TestStep` da definição. Não é obrigatório anexar imagens.
-   Ao finalizar, todos os passos da execução devem estar preenchidos.
    O `executionStatus` passa a `FINALIZED`, e o `testStatus` geral é
    calculado a partir dos status dos passos: `FAILED` se algum passo
    falhar; caso contrário, `PASSED`. Nenhum dos status gerais é
    informado diretamente pelo cliente.
-   Uma execução finalizada é imutável. Alterações posteriores no
    `TestCase` ou nos seus passos não alteram seu snapshot.
-   A exclusão de um `TestCase` é permitida e remove suas execuções e
    respectivos resultados em cascata. A exclusão de uma `Folder`
    também remove os casos de teste e todo o conteúdo subordinado.
-   A geração de PDF das execuções é uma funcionalidade planejada.

## 6. IDs e persistência

-   `ProjectId` e `FolderId` são tipos de domínio que encapsulam UUID.
-   As entidades de persistência utilizam `UUID`.
-   O domínio não deve depender de `ProjectEntity` ou `FolderEntity`.
-   A conversão entre IDs do domínio e entidades JPA é responsabilidade
    dos mappers/repositórios de infraestrutura.

### 6.1 Decisão sobre relacionamentos JPA

Decisão reafirmada em 05/11/2026: - A `FolderEntity` continuará
armazenando `projectId` e `parentFolderId` como campos `UUID`. - Não
será adotado `@ManyToOne` neste momento. - Os campos UUID representam os
identificadores relacionados, mas, isoladamente, não informam ao
Hibernate que são associações JPA. - Não é necessário transformar esses
campos em objetos `ProjectEntity` e `FolderEntity` para manter o domínio
desacoplado. - A aplicação continuará validando as regras de negócio nos
Use Cases.

### 6.2 Chaves estrangeiras (FKs) --- decisão e pendência

Objetivo desejado: - `folder.project_id` deve referenciar
`project.id`. - `folder.parent_folder_id`, quando não nulo, deve
referenciar `folder.id`.

Importante: - Com os campos UUID simples e sem associações JPA, o
Hibernate não deduz automaticamente essas FKs apenas pelo nome/tipo dos
campos. - A FK é uma restrição do banco de dados; ela garante que o ID
referenciado exista. - A FK de `parent_folder_id` não garante que pai e
filha pertençam ao mesmo projeto. Essa regra continua sendo validada
pelo Use Case.

Decisão de implementação: - Preferência atual: manter os UUIDs simples
e, quando formos adicionar as FKs, criá-las via SQL, sem introduzir
`@ManyToOne`. - Foi considerada a alternativa de criar
`src/main/resources/schema.sql` e configurar a inicialização SQL para
ocorrer depois do Hibernate. Entretanto, o usuário ainda **não
implementou nada dessa configuração**. - Também foi mencionada a
possibilidade futura de usar Flyway, mas isso exigiria adicionar
dependência e migrations; não é a opção mais simples para o estágio
atual.

Pendências antes de aplicar FKs: 1. Conferir o valor atual de
`spring.jpa.hibernate.ddl-auto` no
`application.properties`/`application.yml`. 2. Conferir os nomes reais
das tabelas e colunas geradas pelo Hibernate (`project`, `folder`, `id`,
`project_id`, `parent_folder_id`, ou os nomes efetivamente
configurados). 3. Verificar se já existem dados inválidos antes de
adicionar as restrições. 4. Definir a execução do SQL depois da criação
das tabelas pelo Hibernate. 5. Evitar executar
`ALTER TABLE ... ADD CONSTRAINT` repetidamente sem verificar se a
constraint já existe.

SQL conceitual a ser adaptado aos nomes reais do schema:

``` sql
ALTER TABLE folder
ADD CONSTRAINT fk_folder_project
FOREIGN KEY (project_id)
REFERENCES project(id);

ALTER TABLE folder
ADD CONSTRAINT fk_folder_parent
FOREIGN KEY (parent_folder_id)
REFERENCES folder(id);
```

Nenhum arquivo `schema.sql`, migration ou configuração de FK foi criado
até o momento desta atualização.

## 7. Folder --- entidade de domínio

A classe de domínio `Folder` possui: - `FolderId id` - `String name` -
`ProjectId projectId` - `FolderId parentFolderId` (nullable)

O construtor de criação gera um novo `FolderId`, valida nome não vazio e
`projectId` não nulo. O construtor de reconstrução recebe o ID
existente.

`parentFolderId` deve continuar podendo ser `null`; não usar `Optional`
como campo da entidade.

Foi observado que Lombok `@Setter` em todos os campos pode permitir
alterações irrestritas. Como melhoria futura, considerar setters mais
restritos e métodos de domínio explícitos para alterações permitidas.

## 8. Folder --- entidade de persistência

A `FolderEntity` compartilhada pelo usuário possui a seguinte estrutura
conceitual:

``` java
@Entity
@Data
@RequiredArgsConstructor
public class FolderEntity {
    @Id
    private UUID id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @NotNull
    private UUID projectId;

    @Nullable
    private UUID parentFolderId;

    @Nullable
    @Column(nullable = false, updatable = false)
    private Instant createdOn;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdOn == null) {
            createdOn = Instant.now();
        }
    }
}
```

Ajustes discutidos: - Remover `unique = true` de `name`, pois nomes
repetidos serão permitidos. - `createdOn` tem `nullable = false` no
banco e é preenchido em `@PrePersist`; portanto, remover `@Nullable`
desse campo. - Considerar `@Getter`, `@Setter` e `@NoArgsConstructor` em
vez de `@Data` e `@RequiredArgsConstructor`, para evitar `equals`,
`hashCode` e `toString` gerados indiscriminadamente em entidade JPA e
deixar explícito o construtor sem argumentos. - `projectId` e
`parentFolderId` continuam como UUIDs simples por decisão atual. - Ainda
é necessário verificar se as anotações de validação (`@NotBlank`,
`@NotNull`) estão sendo aplicadas no ciclo de persistência desejado; as
constraints `nullable = false` do banco são uma proteção separada.

## 9. Repositórios de Folder

A interface de domínio `FolderRepository` foi discutida com operações
semelhantes a:

``` java
public interface FolderRepository {
    Folder save(Folder folder);
    Optional<Folder> findById(FolderId id);
    List<Folder> findAll();
    void delete(FolderId id);
    boolean updateName(FolderId id, String name);
    List<Folder> findFolderByProjectId(ProjectId projectId);
    List<Folder> findByParentFolderId(FolderId parentFolderId);
}
```

A assinatura real pode ter evoluído; confirmar no código antes de
alterar.

A infraestrutura possui: - `FolderEntityRepository`, repositório Spring
Data JPA. - `JpaFolderRepository`, implementação da interface de
domínio, responsável por converter domínio ↔ entidade.

Observações já discutidas: - `save()` foi concebido como operação de
criação: verifica se o ID já existe e lança exceção específica em caso
de duplicidade. - A verificação `existsById` não elimina condição de
corrida; a PK do banco é a proteção final. - `updateName()` faz
atualização direcionada e retorna `true` se a consulta afetar linhas. O
comportamento quando o nome novo é igual ao antigo pode depender do
banco/consulta. - Para consultas futuras, implementar busca por projeto
e busca por pasta pai. - Em operações JPA de atualização direta,
observar `@Modifying` e transação.

## 10. Inputs e Outputs

-   Input é o conjunto de dados de que o Use Case precisa; não precisa
    corresponder exatamente ao corpo JSON.
-   O Controller pode combinar parâmetros de rota e corpo HTTP para
    construir o Input.
-   Output é o resultado que o Use Case entrega ao chamador; o
    Controller pode convertê-lo em resposta HTTP.

### FolderOutput

Foi discutido que o output básico deve conter: - `id` - `name` -
`projectId` - `parentFolderId` (nullable)

Não precisa conter `projectName` ou `parentFolderName` neste momento.

Para exibição hierárquica futura, criar um output específico, por
exemplo `FolderTreeOutput`, com `children`, e um
`FindFolderTreeByProjectIdUseCase`. Evitar complicar o output básico.

### Endpoints conceituais

-   Criar pasta raiz: `POST /projects/{projectId}/folders`, body com
    `name`; o Controller monta o Input com `parentFolderId = null`.
-   Criar subpasta: `POST /folders/{parentFolderId}/subfolders`, body
    com `name`; o projeto pode ser derivado da pasta pai ou informado e
    validado.
-   A API ainda pode evoluir; esses caminhos são sugestões, não contrato
    definitivo.

## 11. CreateFolderUseCase --- andamento

Código mais recente compartilhado pelo usuário (com imports e formatação
normalizados):

``` java
@Service
public class CreateFolderUseCase {
    private final FolderRepository folderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreateFolderUseCase(
            FolderRepository folderRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.folderRepository = folderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FolderOutput execute(CreateFolderInput input) {
        long start = System.nanoTime();

        if (input.parentFolderId() != null) {
            var parentFolder = folderRepository.findById(input.parentFolderId())
                    .orElseThrow(() ->
                            new ParentFolderNotFoundException(input.parentFolderId())
                    );

            if (!input.projectId().equals(parentFolder.getProjectId())) {
                throw new FolderProjectMismatchException(
                        parentFolder.getName(),
                        parentFolder.getProjectId(),
                        input.name(),
                        input.projectId()
                );
            }
        }

        var folder = new Folder(
                input.name(),
                input.projectId(),
                input.parentFolderId()
        );

        var saved = folderRepository.save(folder);

        long duration = (System.nanoTime() - start) / 1_000_000;

        eventPublisher.publishEvent(
                new FolderCreatedEvent(saved.getName(), saved.getId(), duration)
        );

        return FolderOutput.from(saved);
    }
}
```

Regras já cobertas: - Se `parentFolderId` for informado, a pasta pai
precisa existir. - A pasta pai e a nova pasta precisam pertencer ao
mesmo projeto. - Cria o objeto de domínio somente depois dessas
validações. - Persiste a pasta. - Publica evento de criação. - Retorna
`FolderOutput`. - Executa dentro de `@Transactional`.

Pendência importante: - Ainda falta validar que `input.projectId()`
corresponde a um projeto existente, inclusive na criação de pasta raiz
(`parentFolderId == null`). A recomendação foi injetar
`ProjectRepository` e buscar o projeto, lançando
`ProjectNotFoundException` quando ausente. - Remover imports não
utilizados, como `CacheEvict` se ainda estiver presente. - O código não
foi apresentado como compilado/testado; revisar imports, nomes reais das
classes e assinaturas.

### FolderProjectMismatchException

A decisão foi usar nomes e IDs dos projetos disponíveis, sem exigir o ID
da pasta nova (que ainda não existe antes da persistência). A versão
discutida recebe: - nome da pasta pai; - `ProjectId` da pasta pai; -
nome da nova pasta; - `ProjectId` informado para a nova pasta.

A mensagem pode explicar que os projetos são diferentes. A exceção é
lançada antes de persistir.

## 12. UpdateFolderUseCase --- andamento

A versão discutida: - Busca a pasta por `FolderId`, lançando
`FolderNotFoundException` se não existir. - Guarda o nome antigo. -
Converte `parentFolderId` para String quando não nulo. - Executa
`folderRepository.updateName(id, input.name())`. - Se não houver linha
afetada, lança `FolderNotFoundException`. - Publica
`FolderUpdatedEvent`. - Retorna `FolderOutput` com nome novo e demais
dados da pasta.

Observações: - A entidade de domínio carregada mantém o nome antigo
porque `updateName()` atualiza diretamente no banco; o Output usa
`input.name()`, o que é coerente para essa operação simples. - Para
alterações com múltiplos campos ou regras, preferir carregar, alterar o
objeto de domínio e persistir. - O `duration` deve ser calculado como
`(System.nanoTime() - start) / 1_000_000`. - A invalidação de cache com
`@CacheEvict` só funciona corretamente se a chave corresponder à usada
no cache. Para garantir invalidação após commit, considerar estratégia
explícita after-commit. - Importar
`org.springframework.transaction.annotation.Transactional` para
transações Spring.

## 13. Eventos e handlers

Eventos de domínio/aplicação são publicados por
`ApplicationEventPublisher`.

Para eventos de criação/atualização/exclusão que dependem de transação,
foi adotado o padrão:

``` java
@Async
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void handle(FolderCreatedEvent event) {
    // ...
}
```

Pontos importantes: - Não é necessário alterar o record do evento nem a
chamada `publishEvent` ao trocar `@EventListener` por
`@TransactionalEventListener`. - `@TransactionalEventListener` executa
após commit e, por padrão, não executa se não houver transação ativa. -
`@Async` executa o handler em outra thread; falhas no handler não
desfazem a transação já confirmada. - Para efeitos externos críticos que
precisem de entrega confiável, considerar Transactional Outbox no
futuro. - `@EnableAsync` deve ficar em uma classe `@Configuration`
dedicada, não no handler. - `@RepositoryEventHandler` é para eventos do
Spring Data REST; não é necessário para eventos publicados manualmente
via `ApplicationEventPublisher`. - Eventos de visualização podem não
ocorrer dentro de transação; avaliar `@EventListener` comum para esses
casos.

## 14. Funcionalidades específicas de Folder --- andamento

Implementados:

- `FindRootFoldersByProjectIdUseCase`: lista as pastas raiz de um projeto
  (`parentFolderId == null`).
- `FindSubFoldersUseCase`: lista as filhas imediatas de uma pasta.
- `MoveFolderUseCase`: movimenta uma pasta, valida se o projeto pai é o
  mesmo e impede movimentações que criariam ciclos.
- `FindFolderTreeByProjectIdUseCase`: monta a árvore completa de pastas
  do projeto, começando pelas raízes e buscando recursivamente os
  descendentes.

`FindFolderTreeByProjectIdUseCase` retorna uma lista de
`FolderTreeOutput`, que contém os dados da pasta e uma lista `children`
com as subárvores. O use case mantém os IDs do caminho atual durante a
recursão para detectar ciclos; remove cada ID ao sair do ramo para não
confundir pastas irmãs com ciclos.

Após montar a árvore, o use case conta recursivamente as pastas e publica
`FolderTreeListedEvent` com o ID do projeto, a quantidade total de pastas
e a duração da consulta/montagem. `FolderEventHandler` recebe o evento
com `@EventListener` e registra essas informações.

Testes adicionados para árvore com vários níveis, projeto sem raízes,
detecção de ciclo e publicação do evento.

Pontos a considerar:

- A implementação atual consulta os filhos de cada pasta durante a
  recursão. Em árvores grandes isso pode gerar várias consultas ao banco;
  avaliar futuramente buscar todas as pastas do projeto em lote e montar
  a hierarquia em memória.
- Ainda não foi criado endpoint HTTP para expor a árvore; não há
  `FolderController` na estrutura atual.
- `FindFolderPathUseCase` pode ser criado se houver necessidade de obter
  somente o caminho ancestral de uma pasta.
- `ReorderFoldersUseCase` fica para depois e exigiria um atributo de
  ordenação.

## 15. Pendências imediatas / próximos passos

1.  Revisar a `FolderEntity`:
    -   remover `unique = true` de `name`;
    -   remover `@Nullable` de `createdOn`;
    -   avaliar trocar `@Data` + `@RequiredArgsConstructor` por
        `@Getter` + `@Setter` + `@NoArgsConstructor`;
    -   manter `projectId` e `parentFolderId` como UUIDs simples.
2.  Revisar o mapper `JpaFolderRepository` para manter a conversão entre
    UUIDs e IDs de domínio.
3.  Adicionar ao `CreateFolderUseCase` a validação de existência do
    projeto via `ProjectRepository`.
4.  Verificar `application.properties`/`application.yml`, especialmente
    `spring.jpa.hibernate.ddl-auto`.
5.  Decidir e implementar as FKs via SQL quando o schema estiver
    confirmado. Ainda não foi criado `schema.sql` nem migration.
6.  Escrever testes para criação de pasta raiz e subpasta, projeto
    inexistente, pasta pai inexistente e divergência de projeto.

### Cenários de teste de criação

-   Criar pasta raiz com projeto existente: sucesso.
-   Criar subpasta com pai existente e mesmo projeto: sucesso.
-   Criar subpasta com pai inexistente: `ParentFolderNotFoundException`.
-   Criar subpasta com projeto diferente do pai:
    `FolderProjectMismatchException`.
-   Criar pasta raiz com projeto inexistente:
    `ProjectNotFoundException`.

------------------------------------------------------------------------

## 16. Como usar este documento com ChatGPT ou Codex

Este documento serve como contexto e registro das decisões do TestFlow.

-   Ao iniciar uma nova conversa, anexar ou colar `TESTFLOW.md` e pedir
    que o assistente o leia antes de sugerir alterações.
-   No Codex, manter o arquivo na raiz do repositório e solicitar
    explicitamente que ele leia `TESTFLOW.md` antes de trabalhar.
-   O documento descreve decisões e progresso, mas não substitui o
    código-fonte: sempre conferir a implementação real antes de assumir
    que algo já foi concluído.
-   Ao final de cada sessão de desenvolvimento, atualizar este documento
    com decisões novas, alterações de regras e pendências, preservando o
    histórico útil e removendo instruções que tenham sido superadas.

## 17. Decisão de arquitetura — migrations iniciais (06/11/2026)

A migration inicial do Flyway (`V1`) deve criar somente as tabelas das entidades já configuradas no código e prontas para persistência. No estado atual, isso inclui `Project` e `Folder`. Entidades planejadas, mas ainda não implementadas/configuradas, não devem ganhar tabelas antecipadamente. Quando cada nova entidade for implementada e seu mapeamento estiver definido, o schema correspondente será adicionado em uma migration Flyway posterior.

### Padrão de comentários no código

Comentários adicionados ou alterados devem ser didáticos e próximos do trecho
explicado, descrevendo regras de negócio, decisões ou efeitos não óbvios.
Em migrations, seguir o padrão da V1, inclusive comentários junto às linhas
de `CONSTRAINT`, `FOREIGN KEY`, `REFERENCES` e `ON DELETE`, quando aplicável.
Ao adicionar ou alterar operações `.stream()` e `.map()`, explicar a
transformação realizada quando isso ajudar a entender a lógica. Evitar
comentários que apenas repetem o que o código já deixa claro, como explicar
um `return`, `toList()` ou uma operação cujo nome já descreve seu efeito.
## 18. Atualização de implementação (09/11/2026)

Esta seção registra o estado implementado até 09/11/2026. As pendências das seções anteriores refletem o histórico do documento; os itens abaixo foram concluídos ou confirmados nessa data.

### 18.1 Itens anteriormente pendentes concluídos

- `FolderEntity` revisada: `name` permite nomes repetidos; `createdOn` não é anotado como nullable; Lombok usa `@Getter`, `@Setter` e `@NoArgsConstructor`; `projectId` e `parentFolderId` permanecem UUIDs simples.
- `JpaFolderRepository` converte entre IDs de domínio e UUIDs das entidades JPA.
- `CreateFolderUseCase` valida a existência do projeto, a existência da pasta pai quando informada e a consistência do projeto entre pai e filha antes de persistir.
- A migration Flyway V1 cria as tabelas `project` e `folder` e define as FKs. A FK de pai é composta (`project_id`, `parent_folder_id`) para referenciar (`project_id`, `id`), consolidando no banco a regra de que pai e filha pertencem ao mesmo projeto. A constraint `UNIQUE (project_id, id)` dá suporte a essa referência composta. As FKs usam exclusão em cascata.
- `spring.jpa.hibernate.ddl-auto=validate` está configurado; o Hibernate valida o schema criado pelas migrations.
- Regras de nome e obrigatoriedade são validadas no domínio e protegidas também por constraints do banco. As anotações Bean Validation presentes nas entidades/requests complementam essas validações quando aplicáveis.
- Os eventos de ações transacionais usam `@TransactionalEventListener(phase = AFTER_COMMIT)`: os handlers de log recebem os eventos após o commit, para registrar ações confirmadas. Os handlers assíncronos ficam habilitados por configuração dedicada em `AsyncConfig`.
- Foram adicionados testes dos use cases de pastas descritos abaixo. Os testes atuais cobrem a camada de aplicação; controllers de Folder e respectivos testes HTTP ainda serão implementados quando o controller for criado.

### 18.2 Use cases implementados

**Folder:**

- `CreateFolderUseCase`: cria pasta raiz ou subpasta após validar projeto e pai.
- `UpdateFolderUseCase`: atualiza o nome da pasta e publica evento.
- `DeleteFolderUseCase`: verifica existência, remove a pasta e publica evento.
- `GetFolderByIdUseCase`: consulta pasta por ID, com cache e evento de visualização.
- `GetAllFoldersUseCase`: lista pastas e publica evento com quantidade e duração.
- `FindRootFoldersByProjectIdUseCase`: lista pastas raiz de um projeto.
- `FindSubFoldersUseCase`: lista filhas imediatas de uma pasta.
- `FindFolderTreeByProjectIdUseCase`: monta a árvore do projeto, detecta ciclos e publica evento com contagem e duração.
- `MoveFolderUseCase`: move para outra pasta ou para a raiz; valida existência, projeto e ciclos.

O contrato atual de `FolderRepository` também inclui atualização do pai (`updateParentFolder`), busca de raízes por projeto (`findRootFoldersByProjectId`) e busca de filhas por pai (`findByParentFolderId`), além das operações básicas de salvar, consultar, listar, excluir e atualizar nome.

**Project:**

- `CreateProjectUseCase`: cria projeto.
- `UpdateProjectUseCase`: atualiza nome do projeto e publica evento.
- `DeleteProjectUseCase`: exclui projeto.
- `GetProjectByIdUseCase`: consulta projeto por ID.
- `GetAllProjectsUseCase`: lista projetos.

Os nomes das classes acima refletem os nomes atuais no código, inclusive `UserCase` nas duas classes de consulta de projeto.

### 18.3 Itens que continuam planejados

- Criar `FolderController` e expor os casos de uso de Folder por HTTP; depois, adicionar testes de controller/API.
- Implementar entidades e casos de uso de `TestCase`, `TestStep`, `TestExecution` e `TestStepExecution`, incluindo resultados reais e evidências por passo executado.
- Gerar PDFs de execuções.
- Avaliar otimização da montagem da árvore para buscar pastas em lote em vez de consultar os filhos recursivamente.
- Criar buscas de caminho ancestral ou reordenação de pastas se houver necessidade.

## 19. Implementação HTTP de Folder (10/11/2026)

Foi criado `FolderController` com as rotas básicas de CRUD:

- `POST /folders`: cria uma pasta; recebe `name`, `projectId` e `parentFolderId` (nulo para pasta raiz), responde `201 Created` com `FolderResponse`.
- `GET /folders/{id}`: consulta uma pasta por ID.
- `PUT /folders/{id}`: atualiza o nome da pasta.
- `DELETE /folders/{id}`: exclui a pasta e responde `204 No Content`.

`CreateFolderRequest` recebe UUIDs simples no JSON e os converte para `ProjectId` e `FolderId` de domínio. Os requests de criação e atualização limitam o nome a 60 caracteres, alinhado à coluna `folder.name`.

A listagem global plana (`GetAllFoldersUseCase`) não foi exposta neste controller; a consulta da árvore por projeto poderá ser adicionada como rota própria. A alteração de cache de leitura/atualização/exclusão foi alinhada para evitar respostas antigas e a exclusão passou a ocorrer em transação, permitindo que seu evento `AFTER_COMMIT` seja processado após a confirmação.

## 20. Rotas de Folder aninhadas por projeto (10/11/2026)

Esta modelagem substitui as rotas iniciais registradas na seção 19 e representa o contrato atual. As rotas HTTP de Folder usam o projeto como recurso pai. O `projectId` vem da URL; a criação não o repete no body. Operações sobre uma pasta verificam que ela pertence ao projeto informado.

- `POST /projects/{projectId}/folders`: cria pasta; `parentFolderId` opcional no body define se é raiz ou subpasta.
- `GET /projects/{projectId}/folders`: lista pastas raiz.
- `GET /projects/{projectId}/folders/tree`: retorna a árvore completa.
- `GET /projects/{projectId}/folders/{parentFolderId}/subfolders`: lista filhas diretas.
- `GET /projects/{projectId}/folders/{folderId}`: consulta pasta.
- `PUT /projects/{projectId}/folders/{folderId}`: atualiza nome.
- `DELETE /projects/{projectId}/folders/{folderId}`: exclui pasta.
- `PATCH /projects/{projectId}/folders/{folderId}/parent`: move pasta; body com `parentFolderId` UUID ou `null` para mover à raiz.

### 20.1 Validação do projeto nas consultas de pastas (10/11/2026)

As consultas de pastas raiz, subpastas e árvore completa verificam a existência do projeto antes de consultar as pastas. Se o projeto não existir, lançam `ProjectNotFoundException`, convertida pelo `GlobalExceptionHandler` em HTTP 404. A consulta de subpastas também verifica se a pasta pai pertence ao projeto indicado.

## 21. Testes HTTP e documentação da API (10/11/2026)

Foram criados testes MockMvc com Spring REST Docs para os endpoints de Project e Folder, cobrindo sucesso, conversão de requests/responses, códigos HTTP e projeto inexistente. Os use cases de raízes, árvore completa e subpastas validam a existência do projeto e lançam `ProjectNotFoundException` antes das consultas.

Os cenários HTTP cobertos incluem: criar, listar, buscar, atualizar e excluir projetos; erro 404 para projeto inexistente; criar pasta raiz, listar raízes, carregar árvore completa, listar filhas diretas, buscar, atualizar, excluir e mover uma pasta para a raiz; e erro 404 nas consultas de Folder para projeto inexistente. Os testes de use case cobrem árvore com vários níveis, projeto sem raízes, ciclo na árvore, busca de subpastas e movimentação válida, entre projetos diferentes e para dentro de uma descendente.

A documentação v2 consolidada de Project e Folder está em `src/docs/asciidoc/documentacao.adoc`; a versão anterior foi preservada em `src/docs/archive/documentacao-v1.adoc`. O PDF correspondente à versão atual foi gerado como `src/docs/asciidoc/projectsDoc-v2.pdf`.

Verificação: `gradlew test` e `gradlew asciidoctor` concluídos com sucesso.

## 22. Outros ajustes e verificações (10/11/2026)

- Os mapeadores HTTP `ProjectResponse` e `FolderResponse` usam `from(Output)`; as chamadas do `ProjectController` foram atualizadas para esse nome. `FolderTreeResponse` também converte recursivamente com `from(FolderTreeOutput)`.
- `CreateFolderRequest` agora recebe `parentFolderId` como UUID opcional no body e recebe `projectId` pela rota; converte os valores para IDs de domínio. Os requests de criação e atualização limitam o nome a 60 caracteres, conforme a coluna persistida.
- As consultas por pasta pai, leitura, atualização, exclusão e movimentação verificam o escopo do `projectId` informado. A listagem de subpastas, raízes e árvore também verifica a existência do projeto e lança `ProjectNotFoundException` quando ausente.
- `MoveFolderRequest` aceita UUID do novo pai ou `null` para mover à raiz. O use case mantém a validação de ciclos, projeto e existência.
- Corrigida a expressão da chave de cache em `GetFolderByIdUseCase`. O comportamento atual do cache de pastas após atualização, movimentação e exclusão está registrado na seção 24.
- Os testes de `ProjectController` e `FolderController` usam MockMvc/REST Docs. Os testes de use cases foram atualizados para fornecer `ProjectRepository` e o projeto no escopo, e para usar as novas assinaturas de movimentação e busca de subpastas.
- O aviso de depreciação Gradle foi rastreado com `--warning-mode all --stacktrace`: `StartParameter.isConfigurationCacheRequested` é acessado pela biblioteca Grolifant usada pelo plugin Asciidoctor Gradle 4.0.5. O código da aplicação não origina esse aviso. A migração para o novo modelo do plugin Asciidoctor 5.x foi avaliada, mas não aplicada.

As classes de consulta de Project atualmente se chamam `GetProjectByIdUseCase` e `GetAllProjectsUseCase`; os nomes antigos com `UserCase` foram renomeados.

## 23. Modelo e início da implementação de TestCase (13/11/2026)

Esta seção registra as decisões alinhadas para o bloco de casos de teste e
execuções. Ela complementa a seção 5 e prevalece sobre descrições anteriores
que ainda tratem snapshots ou status de execução como decisões pendentes.

### 23.1 Agregados e organização

- `TestCase` é o agregado que contém a definição do cenário; `TestStep` é
  interno a esse agregado. Ambos possuem UUID próprio, mas não haverá
  repositório, controller ou operações independentes para `TestStep`.
- `TestCaseExecution` é um agregado separado, referencia o caso por ID e
  mantém seu próprio snapshot. `TestStepExecution` pertence à execução e
  também possui UUID próprio.
- A organização de pacotes acordada é `domain/testCase/` para `TestCase`,
  com subpacotes `testStep/` e `testExecution/`; dentro de `testExecution/`,
  `testStepExecution/` contém `TestStepExecution` e seu ID. Para esse domínio,
  os nomes dos pacotes seguem a capitalização CamelCase adotada no projeto.
- O bloco terá dois controllers: um para `TestCase` e outro para
  `TestCaseExecution`. Os passos são manipulados no contexto do respectivo
  recurso pai, sem controllers próprios.

### 23.2 Comportamento acordado

- Na manutenção de `TestCase`, o usuário pode editar nome, objetivo,
  pré-condições e a coleção de passos. Depois de criar o caso, a interface
  oferece as opções de iniciar uma execução ou editar o caso.
- Um `TestCase` pode existir sem nenhum `TestStep`; não há quantidade mínima
  de passos para criar ou manter o caso. A criação de `TestCaseExecution`, porém,
  só é permitida quando o caso possui pelo menos um passo, regra que deve ser
  validada no fluxo de criação da execução antes de gerar o snapshot.
- Ao iniciar uma execução, cria-se e persiste-se `TestCaseExecution` com
  status de execução `IN_PROGRESS`, copiando o título e os textos do caso,
  além dos passos e sua ordem. Esses dados copiados são somente para leitura
  na execução e permanecem iguais mesmo se a definição original for editada.
- Cada passo copiado é um `TestStepExecution` com novo ID, cópia da ordem,
  ação e resultado esperado, e campos próprios para resultado observado,
  status do passo e anexos. O vínculo ao `TestStep` original pode ser
  opcional; a cópia não depende da existência posterior do passo original.
- Anexos são opcionais. Para finalizar, todos os passos precisam estar
  preenchidos. A finalização altera `executionStatus` de `IN_PROGRESS` para
  `FINALIZED`, calcula `testStatus` como falha se algum passo falhou ou
  sucesso caso contrário, e torna a execução imutável.
- A exclusão direta de `TestCase` é permitida e remove suas execuções e
  snapshots. A exclusão de uma pasta também remove os casos e todo o
  conteúdo subordinado. A futura interface deve avisar que o conteúdo será
  excluído junto com a pasta.

### 23.3 Domínio iniciado e próximos passos

- O domínio contém arquivos para `TestCase`, `TestCaseId`, `TestStep` e
  `TestStepId`. Os construtores de criação geram IDs UUID e os construtores
  de reconstituição recebem os IDs existentes.
- O modelo atual de `TestStep` contém `testCaseId`, `stepOrder`, `action` e
  `expectedResult`. O construtor recebe `testCaseId` e `stepOrder`; o backend,
  dentro das regras do agregado `TestCase`, deve determinar a ordem, nunca o
  cliente HTTP. O repositório deve persistir esses campos e ler os passos
  ordenados por `stepOrder`.
- A implementação ainda precisa consolidar a propriedade da coleção e da
  atribuição/reordenação dos passos no agregado `TestCase`. O use case não deve
  calcular a ordem nem manipular `TestStep` fora do agregado.
- `TestStep` recebe `stepOrder` como `Integer` nos construtores para validar
  explicitamente `null` e valores menores que 1; após a validação, armazena o
  valor no campo primitivo `int`.
- As validações atuais ainda estão incompletas: confirmar que os campos
  obrigatórios de `TestCase` são validados também nos construtores; e
  decidir como a regra de ao menos um passo se aplica à criação inicial e às
  atualizações. Objetivo e pré-condições são opcionais, mas valores informados
  compostos somente por espaços devem ser rejeitados.
- A migration V2 cria `testCase` e `testStep`, com colunas de negócio em
  camelCase e nomes de constraints/índice em snake_case. Ela contém FK para
  pasta, exclusão em cascata, validação de ordem positiva e unicidade adiada
  de `(testCaseId, stepOrder)`. Ainda precisa ser validada com Flyway e
  alinhada ao futuro mapeamento JPA, inclusive à estratégia de nomes físicos
  do Hibernate.
- Não há testes de domínio, repositórios, use cases, controllers nem tabelas
  de execução implementados para esse bloco. As tabelas de execução ficam
  para uma migration posterior, quando o modelo correspondente estiver
  definido.

## 24. Cache das consultas de Folder (16/11/2026)

O cache Redis `folders` armazena detalhes de pastas, listas de raízes por projeto e listas de filhas por projeto e pasta pai. As chaves usadas são `<projectId>:<folderId>` para detalhes, `roots:<projectId>` para raízes e `children:<projectId>:<parentFolderId>` para filhas. As consultas repetidas com os mesmos parâmetros reutilizam a entrada correspondente; a árvore completa não possui uma entrada própria neste cache.

As alterações de cache são processadas por listeners síncronos `AFTER_COMMIT`, separados dos listeners assíncronos de log. Assim, as entradas não são modificadas antes da confirmação da transação.

- Na criação de uma pasta, o cache não é alterado; permanece o listener de log de criação.
- Após atualizar o nome, o listener atualiza o detalhe e, se a lista de raízes ou de filhas já estiver armazenada, substitui ou inclui a pasta nessa lista. Os demais itens e sua ordem são preservados.
- Após mover uma pasta, o listener atualiza o detalhe cacheado com o novo pai, remove a pasta da lista de origem e a inclui na lista de destino. As listas não existentes permanecem ausentes; `null` como pai representa a lista de raízes.
- Após excluir uma pasta, todas as entradas de `folders` são removidas, pois a exclusão pode remover descendentes em cascata.
- Após excluir um projeto, todas as entradas de `folders` também são removidas depois do commit, pois a exclusão do projeto remove suas pastas em cascata. A exclusão do projeto é transacional.

Foram adicionados testes para a atualização seletiva das entradas de detalhe e listas, movimentação entre listas e processamento dos listeners de eventos após o commit. A configuração da tarefa `test` também exibe eventos de testes e saídas padrão.

## 25. Reorganização HTTP e estado atual de TestCase (16/11/2026)

### 25.1 Pacotes HTTP

- Os controllers, requests e responses existentes de Project e Folder foram
  movidos para `http/project/` e `http/folder/`, cada um com os subpacotes
  `controller/`, `request/` e `response/`.
- `GlobalExceptionHandler` agora fica diretamente em `http/` por ser
  compartilhado pelos recursos.
- Os testes HTTP de Project e Folder acompanham seus controllers em
  `src/test/java/testflow/TestFlow/http/{project,folder}/controller/`.
- Foram criados `package-info.java` para manter registrados no Git os
  pacotes planejados de `http/testcase/`, `teststep/`, `testexecution/` e
  `teststepexecution/`. Esses pacotes ainda não contêm controllers ou DTOs.
- Não foram encontradas referências Java aos pacotes HTTP antigos sob
  `infrastructure.repository.*.http` ou `infrastructure.http`.

### 25.2 Revisão pendente de TestCase/TestStep

- Os pacotes de domínio usam a capitalização `testCase/testStep` definida para
  esse recurso. O Git no Windows está configurado com `core.ignorecase=true`;
  não manter versões duplicadas dos mesmos arquivos em caminhos que diferem
  apenas por maiúsculas/minúsculas.
- A implementação atual de `TestStep` guarda `testCaseId` e `stepOrder` e
  valida nos construtores que a ordem não seja nula nem menor que 1.
- Ainda é necessário garantir as invariantes de `TestCase` nos construtores e
  concentrar nele a criação e reordenação dos passos. A regra de quantidade
  mínima de passos deve ser aplicada de forma compatível com o fluxo de
  criação e edição.
- `compileJava` e `compileTestJava` concluíram com sucesso usando o JBR
  incluído no IntelliJ IDEA.
- A suíte executou 29 testes: 28 passaram e `should_create_project_successfully`
  falhou ao iniciar o contexto Spring porque PostgreSQL não estava disponível
  em `localhost:5432`. Os testes HTTP de Project e Folder passaram.
- `asciidoctor -x test` concluiu com sucesso. A tarefa foi executada sem
  repetir a suíte, que já havia sido executada e teve a falha de ambiente
  descrita acima.

## 26. Edição conjunta de TestCase e TestSteps (19/11/2026)

O endpoint `PATCH /testCases/{id}` recebe `UpdateTestCaseAndChildrenRequest`
com os campos `name`, `objective`, `preconditions` e a lista `steps`. Cada
passo enviado inclui `id`, `stepOrder`, `action` e `expectedResult`. O ID do
TestCase vem da URL; os IDs dos passos identificam os passos existentes que
serão atualizados.

O request valida `name` como obrigatório, com 3–100 caracteres; `objective`
e `preconditions` são opcionais e, quando informados, também devem ter
3–100 caracteres. A lista `steps` é obrigatória e validada em cascata. Cada
passo exige ID, ordem positiva, `action` e `expectedResult` não vazios, ambos
com 10–500 caracteres. O controller converte o request para
`UpdateTestCaseAndChildrenInput` antes de chamar o caso de uso.

Foram adicionados os modelos JPA `TestCaseEntity` e `TestStepEntity`, seus
repositórios Spring Data e `JpaTestCaseRepository`, que implementa
`TestCaseRepository` e converte entre entidades e objetos de domínio. O
construtor de consulta de `TestCase` também atribui o nome recebido, para que
o domínio preserve o valor atual ao carregar uma entidade.

O `UpdateTestCaseAndChildrenUseCase` trata o envio como uma única operação
transacional: busca o TestCase e seus passos atuais, exige que a lista recebida
contenha exatamente todos os passos existentes, sem IDs repetidos nem passos
de outro caso, e valida que `stepOrder` seja positivo, sem duplicatas e
contínuo a partir de 1. A operação edita dados do TestCase e dos passos e
permite reordená-los; não cria nem remove passos. Se uma validação ou
persistência falhar, a transação não deve confirmar atualizações parciais.

O caso de uso indexa os passos atuais pelo UUID para comparar o conjunto de IDs
e obter os valores anteriores independentemente da ordem enviada. Campos cujo
valor não mudou são ignorados. Para cada campo alterado, ele usa
`UpdateTestObjCommand` com o ID, tipo (`TestCase.class` ou `TestStep.class`),
campo e valor novo. O `JpaTestCaseRepository` busca a entidade correspondente,
permite apenas campos compatíveis com o tipo, valida os limites e salva a
entidade completa. Os campos de TestCase aceitam 3–100 caracteres; `action` e
`expectedResult` de TestStep aceitam 10–500; `stepOrder` deve ser inteiro
positivo.

Os campos sem alteração não são persistidos novamente. Para cada campo
alterado, o caso de uso publica `TestObjectUpdatedEvent` com tipo de objeto,
ID, campo, valor anterior, valor novo e duração. O handler processa o evento
após o commit e invalida o cache `testCases`. Foram adicionados testes para a
edição conjunta, reordenação, lista incompleta, ordem duplicada e caso
inexistente, além dos limites de validação do repositório. Os testes
direcionados do use case e do repositório passaram.

O `TestCaseEventHandler` também registra eventos de criação, visualização,
exclusão e listagem; os respectivos tipos foram adicionados. Esses eventos
representam contratos para os fluxos correspondentes, que ainda precisam de
casos de uso produtores quando essas operações forem implementadas.

## 27. Edição atômica de TestCase e TestSteps (23/11/2026)

### Implementado hoje

- O `PATCH /testCases/{id}` continua sendo a entrada única para editar o
  TestCase e definir sua lista final de passos. O ID de `TestStep` no request
  agora é opcional: sem ID, o passo é novo.
- `UpdateTestCaseAndChildrenUseCase` separa os passos recebidos em existentes,
  novos e removidos. IDs existentes precisam ser únicos e pertencer ao
  TestCase editado. Passos atuais omitidos do request são tratados como
  removidos; `steps: []` remove todos os passos, permitindo que o TestCase
  permaneça sem passos.
- A ordem da lista final deve ser positiva, sem duplicatas e contínua de `1`
  até N. A edição atualiza campos e ordens de passos existentes, salva novos
  passos e exclui os omitidos sob `@Transactional`.
- Foram adicionados os eventos `TestStepCreatedEvent`, `TestStepDeletedEvent`
  e `TestStepsListedEvent` em
  `infrastructure/event/testCase/testStep/`, com handlers no
  `TestCaseEventHandler`. O fluxo de edição publica os eventos de criação e
  exclusão; o evento de listagem existe, mas ainda não tem produtor.
- Os testes do use case cobrem edição/reordenação, lista vazia e exclusão de
  todos, criação de vários passos sem ID, exclusão por omissão, ordem
  duplicada e TestCase inexistente. Os seis testes direcionados passaram em
  23/11/2026.

### Próximos passos

- Concluído em 27/11/2026: `objective` e `preconditions` são opcionais e, se
  informados, não podem conter apenas espaços em branco. A validação HTTP usa
  `@Pattern` e a atualização atômica também rejeita valores em branco.
- Adicionar testes para IDs duplicados, ID de passo pertencente a outro
  TestCase, conteúdo inválido e uma edição combinada com atualização, criação
  e exclusão.
- Criar teste de integração com banco para comprovar rollback real da
  transação quando uma operação falha e verificar a constraint de ordem
  diferida durante reordenação. Os testes unitários com mocks não comprovam
  atomicidade no banco.
- Avaliar controle de concorrência para impedir que edições simultâneas
  baseadas na mesma lista sobrescrevam alterações umas das outras; a entidade
  `TestCase` não possui versionamento otimista neste fluxo.
- Publicar `TestStepsListedEvent` quando houver um caso de uso de listagem de
  passos. A regra de que uma execução exige ao menos um passo deve ser
  validada no fluxo de criação da execução, não na edição do TestCase.

## 28. Revisão final da edição atômica de TestCase e TestSteps (27/11/2026)

- `UpdateTestCaseAndChildrenUseCase.execute` mantém a edição do TestCase e de
  sua lista final de passos na mesma transação. Passos existentes são
  identificados pelo ID, novos passos são criados sem ID, e passos omitidos
  são excluídos. IDs enviados devem ser únicos e pertencer ao TestCase editado.
- A ordem final deve ser positiva, única e contínua de 1 até N. A alteração de
  ordem é feita no próprio fluxo de edição; não é necessário um `moveTestStep`
  separado para reordenar passos como parte da edição completa.
- Campos sem mudança não são persistidos novamente. Atualizações, criações e
  exclusões publicam seus eventos correspondentes; os eventos de atualização
  carregam os valores anterior e novo e a duração da operação.
- `objective` e `preconditions` podem ser nulos; quando informados, precisam
  ter ao menos 3 caracteres e não podem conter somente espaços. `name` aceita
  até 150 caracteres; `action` e `expectedResult` têm mínimo de 10 e não têm
  máximo na infraestrutura (`TEXT`). Requests, inputs e validação do
  repositório foram alinhados a esses limites.
- Os seis testes de `UpdateTestCaseAndChildrenUseCaseTest` passaram. O teste
  `JpaTestCaseRepositoryTest` foi ajustado para rejeitar valores abaixo do
  mínimo e aceitar textos longos nos campos `TEXT`; seus cinco testes passaram.

## 29. Criação, exclusão e alinhamento de TestCase/TestStep (27/11/2026)

- Criados `CreateTestCaseInput`, `CreateTestCaseRequest` e
  `CreateTestCaseAndChildrenUseCase`. O caso de uso verifica a existência do projeto e da
  pasta, valida se a pasta pertence ao projeto, persiste o TestCase e publica
  `TestCaseCreatedEvent`. O request foi criado, mas ainda não está conectado a
  um endpoint.
- Criado `CreateTestStepUseCase`: confere a existência do TestCase e a
  continuidade das ordens existentes, atribui a próxima ordem (`N + 1`), salva
  o passo e publica `TestStepCreatedEvent`.
- Ajustado o fluxo de atualização atômica: `UpdateTestCaseAndChildrenUseCase`
  mantém edição do TestCase e dos passos existentes/novos/removidos na mesma
  transação, validando IDs e ordem final positiva, única e contínua. Os campos
  opcionais `objective` e `preconditions` aceitam `null`, mas rejeitam valores
  compostos apenas por espaços; essa regra também é aplicada no update do
  repositório. Requests e inputs deixaram de impor máximos incompatíveis com o
  banco: `name` tem máximo de 150 e os campos `TEXT` não têm máximo.
- Criados `DeleteTestCaseUseCase` e `DeleteTestStepUseCase`, com endpoints
  `DELETE /testCases/{id}` e
  `DELETE /testCases/{testCaseId}/testSteps/{testStepId}`. A exclusão de um
  TestCase remove seus passos pela exclusão em cascata definida no banco. A
  exclusão de um TestStep valida o vínculo com o TestCase, reordena os passos
  seguintes para manter a sequência contínua e publica eventos de exclusão e
  atualização da ordem. A invalidação do cache `testCases` ocorre após o
  commit.
- Exceção de passo que não pertence ao caso é mapeada para HTTP 400; entidades
  inexistentes continuam retornando HTTP 404.
- Alinhados os limites de atualização aos campos persistidos: `TestCase.name`
  aceita até 150 caracteres; `objective`, `preconditions`, `action` e
  `expectedResult` não têm máximo na infraestrutura (`TEXT`). Os campos
  opcionais `objective` e `preconditions` aceitam `null`, mas rejeitam conteúdo
  composto apenas por espaços. `Project.name` foi limitado a 60 caracteres
  nas validações do domínio, criação e atualização.
- Adicionados testes para criação e exclusão dos casos de uso de TestCase e
  TestStep; os dez testes de criação e os seis testes de exclusão passaram.
  Também foram atualizados os testes de validação do repositório, que aceitam
  valores longos nos campos `TEXT`. O teste de criação de Project passou a usar
  um sufixo UUID para evitar colisão com dados persistidos.

## 30. Testes de edição e desenho da criação completa de TestCase (03/12/2026)

### Testes implementados e verificados

- `UpdateTestCaseAndChildrenUseCaseTest` agora cobre IDs de passo duplicados,
  ID de passo que não pertence ao TestCase e uma alteração combinada com
  atualização, criação e exclusão de passos.
- `UpdateTestCaseAndChildrenRequestValidationTest` cobre conteúdo inválido em
  campos opcionais e nos passos, além de um request válido.
- `UpdateTestCaseAndChildrenDatabaseIntegrationTest` usa PostgreSQL para
  verificar rollback quando uma atualização posterior falha e para comprovar
  a reordenação com a constraint de unicidade diferida.
- Os três grupos foram executados com sucesso: 13 testes passaram. O PostgreSQL
  e o Redis do Compose foram iniciados para a execução e parados ao final.

### Decisões para a criação completa

- `CreateTestCaseInput` recebe a lista de `CreateTestStepInput`. O input de step
  contém somente `action` e `expectedResult`; não recebe `TestCaseId`, pois o
  vínculo é criado durante a montagem do agregado. A rota do caso de uso de
  criação isolada de step também fornece o ID do TestCase separadamente.
- O request de criação sempre recebe `steps`; uma lista vazia é válida e cria
  um TestCase sem passos. O frontend envia `steps: []` nesse caso. Cada step
  presente é validado em cascata. `objective` e `preconditions` continuam
  opcionais.
- O construtor de criação de `TestCase` inicia `steps` como lista vazia.
  `addStep(action, expectedResult)` cria cada step associado ao ID do caso e
  atribui sua ordem conforme a posição atual na lista. O getter de `steps`
  devolve uma cópia imutável; as alterações são feitas pelo agregado.
- O fluxo acordado para `CreateTestCaseAndChildrenUseCase` é montar primeiro o
  agregado em memória: criar o TestCase e adicionar os steps recebidos. Depois,
  dentro da mesma transação, persistir o TestCase uma vez e então persistir seus
  steps. A ordem de persistência no banco é necessária porque a FK de
  `testStep.testCaseId` referencia `testCase.id` e não é diferida.
- O use case já foi renomeado para `CreateTestCaseAndChildrenUseCase`; a
  montagem e a persistência dos steps foram implementadas conforme a seção 31.

## 31. Implementação da criação completa de TestCase (07/12/2026)

- `CreateTestCaseAndChildrenUseCase` agora recebe a lista de
  `CreateTestStepInput`, cria o `TestCase` em memória e adiciona cada step por
  meio de `TestCase.addStep`, que associa o `TestCaseId` e calcula a ordem
  sequencial.
- O caso de uso persiste o `TestCase` uma vez e depois persiste cada
  `TestStep`, dentro da mesma transação. Essa ordem respeita a FK de
  `testStep.testCaseId` para `testCase.id`.
- Após cada step ser persistido, o caso de uso publica `TestStepCreatedEvent`.
  Depois que todos os steps são persistidos, publica `TestCaseCreatedEvent`.
  Os handlers processam esses eventos somente após o commit.
- Uma lista vazia de steps continua criando um `TestCase` sem steps. Se a
  persistência de qualquer step falhar, a transação inteira deve ser revertida.
- `CreateTestCaseUseCaseTestAndChildren` cobre criação sem steps, criação de
  vários steps na ordem recebida, publicação dos eventos dos steps e ausência
  do evento do caso quando a persistência de um step falha. Os oito testes da
  classe passaram.

## 32. Outputs, rotas e estado dos use cases de TestCase (07/12/2026)

### Implementado e decidido hoje

- `TestCaseOutput` foi criado com os dados do caso e um `TestStepOutput`
  aninhado para representar seus steps. O caso de teste é retornado com a
  lista completa de steps; não existe output independente obrigatório para o
  step neste momento, pois ele continua sendo manipulado dentro do agregado.
- A criação completa retorna `TestCaseOutput`. O caso de uso recebe
  `projectId` e `folderId` separadamente, vindos da rota, enquanto o
  `CreateTestCaseInput` recebe apenas nome, objetivo, pré-condições e a lista de
  steps.
- A rota definida para criação é
  `POST /projects/{projectId}/folders/{folderId}/testCases`. O body não contém
  `projectId` nem `folderId`; contém os dados do caso e `steps`. Uma lista vazia
  cria um caso sem steps.
- O update atômico passou a retornar `TestCaseOutput`. Para montar a resposta
  completa, o fluxo precisa buscar novamente o caso e seus steps após as
  alterações, porque o mapper JPA atual reconstrói o `TestCase` sem carregar a
  lista de steps automaticamente.
- A criação persiste o `TestCase` uma vez e depois os steps na mesma transação,
  publicando os eventos de criação correspondentes após o commit.
- Os testes da área de `TestCase` foram ajustados para a assinatura com IDs da
  rota e para o novo input de criação. A suíte completa foi executada com 30
  testes, todos aprovados. Os dois testes de integração passaram com
  PostgreSQL e Redis ativos.

### Pendências registradas em 07/12/2026

- `GetTestCaseByIdUseCase`.
- `FindTestCasesByFolderIdUseCase`.
- Caso a API exponha essa consulta separadamente, um use case para listar os
  steps de um TestCase e publicar `TestStepsListedEvent`.
- `MoveTestCaseUseCase`, que ainda está incompleto e precisa validar o caso,
  a pasta destino, o projeto e persistir a movimentação.
- O bloco de execuções: iniciar execução, consultar execução, listar histórico,
  atualizar resultados dos steps executados e finalizar execução.

### Pendências HTTP registradas em 07/12/2026

- Concluir o controller de criação e ajustar o POST para `201 Created`.
- Revisar o mapping de update para que os IDs de projeto e pasta da rota sejam
  usados ou removidos da rota; eles não devem ficar apenas decorativos.
- Criar os testes HTTP dos endpoints de criação, consulta e atualização que
  retornam `TestCaseOutput`.

## 33. Consultas por TestCase, movimentação e testes HTTP (08/12/2026)

### Use cases e outputs

- `MoveTestCaseUseCase` foi implementado para validar a existência do projeto,
  da pasta de origem, da pasta destino e do TestCase. Também valida se o projeto
  e a pasta recebidos na rota correspondem à localização atual do TestCase e se
  as pastas pertencem ao mesmo projeto.
- Requisições que informam uma pasta/projeto incompatível com a localização do
  TestCase lançam `TestCaseLocationMismatchException`, mapeada para HTTP 400.
  A exceção genérica `EntityDoesNotBelongToProjectException` foi criada e
  registrada junto ao handler de `EntityNotFoundException`, com HTTP 404.
- Mover um TestCase para a pasta em que ele já está é um no-op: retorna o
  `TestCaseOutput` atual com seus steps, sem persistir a movimentação nem
  publicar `TestCaseMovedEvent`.
- Quando há movimentação, o caso é atualizado no repositório, recarregado e
  retornado com seus steps. `TestCaseMovedEvent` registra pasta antiga, pasta
  nova e duração; o handler registra o evento após o commit.
- `GetTestCaseByIdUseCase` busca o TestCase e seus steps, ordena os steps por
  `stepOrder`, retorna `TestCaseOutput`, lança `EntityNotFoundException` para
  IDs inexistentes e publica `TestCaseViewedEvent`.
- `TestCaseSummaryOutput(id, name)` foi criado para a árvore do front. O
  `FindAllTestCasesByFolderIdUseCase` recebe `ProjectId` e `FolderId`, valida a
  existência do projeto e da pasta e confirma que a pasta pertence ao projeto.
  Retorna uma lista de resumos e publica `TestCasesListedEvent` com contagem e
  duração.
- Decisão de API: não haverá endpoint separado para listar steps. O detalhe do
  TestCase inclui os steps em `TestCaseOutput`.

### Rotas de TestCase

- `POST /projects/{projectId}/folders/{folderId}/testCases` cria o caso e
  retorna `201 Created`.
- `GET /projects/{projectId}/folders/{folderId}/testCases` retorna os resumos
  dos casos da pasta.
- `GET /projects/{projectId}/folders/{folderId}/testCases/{testCaseId}` retorna
  o detalhe completo do caso, incluindo steps.
- `PATCH /projects/{projectId}/folders/{folderId}/testCases/{testCaseId}/folder`
  movimenta o caso e retorna `204 No Content`.
- Para a árvore do front, raízes e subpastas são carregadas pelas rotas de
  Folder existentes; ao expandir uma pasta, o front consulta subpastas e
  resumos de TestCases separadamente. Não se carrega `TestCaseOutput` completo
  para compor a árvore.

### Testes executados

- `MoveTestCaseUseCaseTest`: 10 testes passaram.
- `GetTestCaseByIdUseCaseTest`: 3 testes passaram.
- `FindAllTestCasesByFolderIdUseCaseTest`: 5 testes passaram.
- `TestObjectControllerTest`: 8 testes HTTP passaram.
- Os quatro grupos foram executados individualmente com Java 25. A suíte
  completa do projeto não foi executada nesta etapa.

### Pendências atuais

- A invalidação de cache foi deixada para depois, conforme decisão do usuário.
- Já pode ser iniciada a definição do bloco de execuções, incluindo
  `TestCaseExecution` e `TestStepExecution`. A modelagem e as regras ainda
  precisam ser discutidas antes da implementação.
