# TestFlow — Sistema de Temas e Identidade Visual

## 1. Conceito geral do sistema de temas

O TestFlow deverá possuir um sistema de temas visuais, permitindo que o usuário escolha entre diferentes identidades visuais para a aplicação.

A estética descrita neste documento corresponde especificamente ao tema **Frutiger Aero**. Ele será apenas uma das opções disponíveis, e não o padrão visual obrigatório de toda a aplicação.

### Regra fundamental: layout único, temas diferentes

**O layout, a estrutura e a organização da aplicação devem permanecer iguais independentemente do tema selecionado.**

A troca de tema não deve alterar a disposição dos elementos, a estrutura de navegação, a organização das páginas ou os fluxos funcionais.

O que poderá mudar entre os temas:
- Paleta de cores.
- Backgrounds e imagens de fundo.
- Transparência e aparência das superfícies.
- Bordas, sombras, reflexos, refração e iluminação.
- Aparência dos botões, cards, menus e componentes.
- Ícones e assets decorativos.
- Animações, transições e efeitos de interação.

Os temas poderão apresentar níveis diferentes de elaboração visual:

- **Frutiger Aero:** tema mais elaborado, com cenários, transparências, elementos 3D, reflexos e efeitos de profundidade.
- **Temas minimalistas:** fundos simples, superfícies discretas e poucos efeitos visuais.
- **Temas intermediários:** gradientes, transparências moderadas e animações sutis.

Os demais temas não precisam reproduzir a complexidade visual do Frutiger Aero.

## 2. Tema Frutiger Aero — Conceito visual

O tema Frutiger Aero deve possuir uma identidade inspirada em **Frutiger Aero, Glassmorphism e AeroGlass**, com aparência moderna, tecnológica, leve e imersiva.

A referência principal é a imagem da página de projetos: céu azul, nuvens, vegetação verde, prédios ao fundo e componentes de vidro transparente flutuando no primeiro plano.

**Palavras-chave:** Frutiger Aero, Liquid Glass, transparência, refração, profundidade, elementos flutuantes, reflexos, iluminação, formas orgânicas e minimalismo.

## 3. Paleta de cores

A identidade deve utilizar cores vivas, mas equilibradas:

- Azul-celeste e azul profundo como cores predominantes.
- Ciano e turquesa para iluminação e detalhes.
- Verde vibrante para elementos de sucesso e destaque.
- Roxo e violeta para gradientes e elementos secundários.
- Branco para textos e ícones sobre fundos escuros.
- Azul-marinho para textos sobre superfícies claras.

### Cores de vidro e destaque

**Glass Azul — padrão**
- Utilizado em painéis, cards, navegação e componentes comuns.
- Tons de azul, ciano e turquesa.
- Bordas luminosas em azul e ciano.
- Transparência elevada.

**Glass Verde — destaque**
- Utilizado para destacar componentes selecionados, ativos ou que precisam chamar a atenção.
- Deve substituir o Glass Azul nos elementos em destaque, e não apenas adicionar um detalhe verde sobre o vidro azul.
- Utilizar tons de verde, esmeralda e verde-água.
- Manter a mesma qualidade de transparência, reflexos, refração, iluminação e profundidade do Glass Azul.

A regra é: **Glass Azul para o estado padrão; Glass Verde para o estado de destaque.**

## 4. Background e ambiente

O fundo do tema Frutiger Aero deve ser um elemento importante da identidade visual.

Utilizar:
- Céu azul com nuvens suaves e iluminação natural.
- Gramado verde e vegetação ao fundo.
- Árvores e prédios distantes, criando profundidade.
- Desfoque sutil nos elementos mais distantes.
- Gradientes e iluminação ambiental para integrar os componentes.

O cenário deve ser visualmente agradável, mas não pode competir com o conteúdo da aplicação.

Evitar:
- Praias, oceanos e paisagens tropicais.
- Wallpapers excessivamente carregados.
- Elementos decorativos espalhados sem propósito.
- Reflexos exagerados no chão.

## 5. Glassmorphism, refração e superfícies

Os componentes devem apresentar aparência de vidro transparente, e não de vidro fosco ou esbranquiçado.

Características desejadas:
- Alta transparência, permitindo visualizar o background através dos componentes.
- Bordas finas com iluminação ciano, azul ou verde, conforme o estado do componente.
- Reflexos luminosos nas extremidades.
- Blur moderado, sem esconder o cenário.
- Sombras suaves para transmitir profundidade.
- Gradientes sutis de transparência.
- Sensação de espessura e volume nos componentes principais.

### Refração do vidro

Adicionar um efeito de **refração óptica sutil**, simulando a maneira como a luz e o cenário são visualmente distorcidos ao atravessar uma superfície de vidro.

O efeito deve apresentar:
- Pequenas distorções do background nas proximidades das bordas dos painéis.
- Leve deslocamento e deformação visual dos elementos vistos através do vidro.
- Refração um pouco mais perceptível nas bordas curvas e nas regiões de maior espessura.
- Reflexos luminosos que acompanhem a curvatura dos componentes.
- Sensação de profundidade e espessura, especialmente nos cards orgânicos.

A refração deve ser discreta e elegante. O objetivo não é deixar o conteúdo ilegível ou criar distorções exageradas, mas transmitir a sensação de que existe uma camada real de vidro entre o observador e o background.

O efeito pode ser mais evidente nos componentes orgânicos e nos cards selecionados, enquanto painéis comuns devem apresentar uma refração mais suave.

**Importante:** não confundir refração com blur. O blur suaviza os elementos ao fundo; a refração altera sutilmente sua aparência e posição visual, como acontece ao observar objetos através de vidro.

O vidro deve parecer um material físico, com transparência, espessura, refração e reflexos realistas.

Evitar excesso de superfícies opacas ou painéis brancos.

## 6. Formas e componentes

A interface deve utilizar uma combinação de:
- Painéis de vidro com cantos arredondados.
- Cápsulas translúcidas para navegação e botões.
- Alguns elementos, como box em destaque do carrosel de Projetos, com bordas orgânicas e assimétricas.
- Ícones e ilustrações 3D com aparência de vidro.
- Elementos flutuantes com profundidade.
- Gradientes luminosos em elementos de destaque.

As formas orgânicas devem ser utilizadas com moderação, principalmente para destacar elementos importantes.

## 7. Página de projetos

A página de projetos(LandingPage.png) deve seguir a composição da imagem de referência.

Elementos principais:
- Navegação horizontal em formato de cápsula translúcida.
- Logo do TestFlow.
- Opções de navegação: Projetos, Execuções e Testes Pendentes.
- Título centralizado: "Seus Projetos".
- Botão "Criar projeto".
- Carrossel de projetos centralizado.

### Carrossel de projetos

**Card selecionado:**
- Maior que os demais.
- Posicionado no centro.
- Formato orgânico, com deformação convexa para fora.
- Deformação distribuída pelos quatro lados.
- Aparência de vidro líquido moldado.
- Bordas luminosas.
- Utilizar Glass Verde.
- Refração sutil.
- Maior destaque visual e profundidade.

**Cards não selecionados:**
- Formato retangular convencional.
- Bordas retas, sem deformações orgânicas.
- Menores que o card central.
- Leve perspectiva 3D, mantendo a orientação retangular.
- Utilizar Glass Azul.
- Transparência.

**Composição:**
- O carrossel deve permanecer centralizado.
- Os cards devem parecer suspensos acima do gramado.
- Deve existir uma distância visual perceptível entre os cards e o chão.
- Não utilizar reflexos dos cards no chão.
- Setas laterais discretas para navegação.

## 8. Navegação

Priorizar a navegação horizontal e os elementos flutuantes.

A navegação deve ser discreta e integrada ao ambiente visual.

Utilizar Glass Azul nos itens comuns e Glass Verde no item atualmente selecionado.

## 9. Botões e interações

Os botões devem manter a identidade de vidro.

Características:
- Formato arredondado ou de cápsula.
- Fundo translúcido.
- Bordas luminosas.
- Reflexos e refração discretos.
- Ícones simples e modernos.
- Hover com aumento sutil de tamanho.
- Pequena elevação ou deslocamento ao interagir.
- Transições suaves.
- Troca de cor de Azul(padrão) pra Verde(em destaque) apenas depois de interagir, não durante o hover.

Botões comuns devem utilizar Glass Azul. Botões ou ações em destaque poderão utilizar Glass Verde.

## 10. Aplicação da identidade nas demais telas ------------------------------------------------------AQUI--------------------------------------------------------------

A estética deve ser consistente em todo o tema, respeitando a finalidade de cada tela.

- **Projetos:** carrossel 3D, cards orgânicos e elementos flutuantes.
- **Pastas:** explorador hierárquico com painéis translúcidos.
- **Casos de teste:** interface organizada, o form de preenchimento com tabelas e painéis minimalistas(sem nenhum efeito de vidro, apenas os botões do form podem usar glass) .
- **Execuções:** indicadores luminosos, status e linhas do tempo.
- **Testes pendentes:** lista de testes com indicadores de Projeto, Pasta(nome) e situação.

As telas funcionais devem priorizar legibilidade e produtividade. Não é necessário utilizar deformações orgânicas em todos os componentes.

## 11. Animações e transições

Cada tema poderá possuir animações próprias, desde que não alterem o funcionamento ou a organização do layout.

No Frutiger Aero, podem ser utilizadas:
- Transições suaves entre páginas.
- Efeitos de flutuação discretos.
- Reflexos luminosos animados.
- Pequenas alterações de profundidade no hover.
- Transições orgânicas no carrossel.
- Mudanças suaves entre Glass Azul e Glass Verde.
- Movimentos sutis de iluminação e reflexos nas superfícies.

Os demais temas poderão utilizar animações mais discretas ou praticamente nenhuma animação.

As animações devem respeitar a preferência de movimento reduzido do sistema operacional.

## 12. Responsividade e usabilidade

A estética não deve prejudicar a experiência de uso.

- Manter contraste adequado entre textos e fundos.
- Garantir legibilidade mesmo com transparência e refração.
- Adaptar o carrossel para telas menores.
- Evitar excesso de blur e distorção em tabelas e textos.
- Preservar hierarquia visual e espaçamento.
- Oferecer alternativas de fundo ou superfícies mais sólidas quando necessário.

## 13. Arquitetura do sistema de temas

A implementação deve considerar que Frutiger Aero é apenas um tema dentro de um sistema maior.

Requisitos:
- Permitir alternar entre temas sem alterar o layout.
- Centralizar cores, transparências, sombras, bordas, refração e demais propriedades visuais em tokens ou variáveis de tema.
- Permitir que cada tema defina seu próprio background, paleta, superfícies e efeitos.
- Permitir que temas mais simples não precisem utilizar assets 3D, cenários ou efeitos complexos.
- Manter componentes reutilizáveis e adaptáveis ao tema ativo.
- Não codificar cores específicas diretamente nos componentes quando elas puderem vir dos tokens do tema.
- Manter os estados funcionais dos componentes independentes de sua aparência visual.

## 14. Diretriz principal

**O TestFlow terá um único layout e diferentes identidades visuais.**

A estrutura, a disposição dos elementos, a navegação e os fluxos funcionais devem permanecer consistentes entre todos os temas().

Apenas a apresentação visual e algumas animações poderão mudar.

O tema Frutiger Aero deve ser a opção mais expressiva e imersiva, combinando:

1. **Frutiger Aero:** cores, cenário natural, céu, vegetação e iluminação.
2. **Glassmorphism:** transparência, reflexos, refração e superfícies de vidro.
3. **Minimalismo funcional:** organização, legibilidade e ausência de elementos desnecessários.

A imagem da página de projetos deve ser considerada a principal referência estética especificamente para o tema Frutiger Aero.

Os demais temas não precisam reproduzir esse cenário ou essa complexidade visual. Devem apenas respeitar o mesmo layout e funcionamento geral do TestFlow.
