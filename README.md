# Navy • Gêmeo Digital do Porto de Santos (APS) — Módulo Marítimo (Lineup)

Aplicativo Android nativo em **Kotlin + Jetpack Compose (Material Design 3)** desenvolvido para a disciplina de **Desenvolvimento de Software para Dispositivos Móveis (UniRV)**.

Esta entrega contempla integralmente o **front-end do Módulo Marítimo (Lineup de Navios)** operando com **dados mocados em memória** (`SantosPortDefaultData`) para testes visuais, validação de gestos no `Canvas` e regras de negócio portuárias, com identidade visual em **Modo Escuro Marítimo (`Navy Dark`)** sutilmente diferenciada do protótipo claro original (com opção de alternar entre tema escuro e claro nas configurações).

---

## Funcionalidades Implementadas (Entrega 1 — Front-end Mocado)

### 1. Lineup Portuário de 60 Berços (`LineupScreen`)
- **Painel de KPIs em tempo real:** exibe quantidade de berços no filtro, navios programados e volume total em toneladas.
- **Seletor de Tábua de Marés Ativa:** alternância dinâmica entre `Novembro / 2026`, `Junho / 2026` e `Setembro / 2026`.
- **Busca e Filtros:** busca textual por berço, setor, margem, navio ou IMO, além de `FilterChip` horizontais para as **11 categorias de carga (`CargoCategory`)**.
- **Paginação Fluida:** exibição de **5 berços por página** (12 páginas para os 60 berços).
- **Timeline Interativa em `Canvas` (30 dias):**
  - Grade de 30 dias com rolagem horizontal fluida e curva senoidal da maré plotada no eixo inferior.
  - **Sombreamento de Maré Baixa Crítica (`RN002`):** destaca em vermelho os dias bloqueados na tábua ativa.
  - **Cascos Normatizados (`RN005`):** cores por status operacional — **Operando / Prioridade** (`#E74C3C`), **Programado** (`#E67E22`) e **Confirmado** (`#2ECC71`).
  - **Manipulação Direta por Gestos:**
    - *Toque no navio:* abre o diálogo `ShipMooringDialog` preenchido para edição ou exclusão.
    - *Toque em dia livre:* abre o diálogo de nova atracação pré-preenchido no berço e dia tocados.
    - *Pressionar e arrastar (`detectDragGesturesAfterLongPress`):* permite deslocar o casco ao longo dos dias ou redimensionar as alças esquerda/direita (`Início`/`Fim`) com feedback visual em tempo real e bloqueio automático em caso de colisão ou maré baixa.

### 2. Regras de Negócio Aplicadas Localmente
- **RN001 (Anti-Sobreposição Temporal):** `Berth.hasOverlap()` impede cadastrar, editar, arrastar ou redimensionar um navio sobre a janela de outro navio no mesmo berço (`(FA <= IB) || (FB <= IA)`).
- **RN002 (Bloqueio Hidrodinâmico em Maré Baixa):** `Berth.getBlockedDays()` e `Berth.getLowTideConflictDays()` impedem atracações ou arrastes sobre dias classificados como maré baixa na tábua ativa.
- **RN003 (Compatibilidade de Perfil de Carga):** 11 categorias portuárias padronizadas (`CargoCategory`) com cores e rótulos dedicados.
- **RN004 (Cálculo Determinístico de Estadia):** `calculateDeterministicStayDays()` calcula $D_{\text{dias}} = \lceil \text{Tonelagem} / \text{TaxaDia} \rceil$ dentro do diálogo modal.
- **RN005 (Status Visual Normatizado):** `ShipStatus` com paleta oficial para Operando, Programado e Confirmado.
- **RN007 (Unicidade de Código IMO):** validação no cadastro/edição de embarcações (`IMO-xxxxxxx`).

### 3. Telas Complementares do Módulo Marítimo e Sistema
- **Cadastro e Gestão de Berços (`PortBerthsScreen`):** listagem, busca e CRUD em memória dos 60 berços oficiais (Margem Direita / Santos e Margem Esquerda / Guarujá).
- **Catálogo de Perfis de Carga (`PortCargosScreen`):** busca e CRUD de 15 perfis de mercadorias (`CRG-01` a `CRG-15`) com taxas nominais em t/dia e a lista de berços/píeres compatíveis por categoria.
- **Catálogo de Navios & IMO (`PortShipsScreen`):** busca e CRUD de 30 embarcações mercantes com validação de IMO único no formato `IMO-` + 7 dígitos.
- **Tábua de Marés e Restrições (`PortTidesScreen`):** visualização dos 30 dias com alturas mínima/máxima consolidadas de **48 medições diárias (30 em 30 minutos = 1.440 leituras/mês)** e gráfico diário expansível em `Canvas`.
- **Programação Geral de Atracações (`PortArrivalsScreen` — RF009):** lista consolidada e pesquisável de todas as atracações nos 60 berços, com KPIs (atracações, toneladas, navio-dias) e filtro por status (RN005), sincronizada reativamente com o `LineupScreen`.
- **Configurações & Modo Mockado (`SettingsScreen`):** alternância entre **Modo Escuro (`Navy Dark`)** e **Modo Claro**, botão para restaurar os dados mocados iniciais, endereço da API REST persistido e botão **Testar Conexão** (qualquer resposta HTTP conta como servidor acessível). O menu lateral mostra o indicador de estado da API; os cadastros continuam mocados em memória.

---

## Módulo Ferroviário — FIPS, Pera e Serra (RF010–RF016)

Estado próprio em `RailViewModel` com dados mocados em `FipsRailDefaultData` (15 locomotivas, 60 vagões, 5 composições, 6 moegas, 5 AMVs, 3 eixos da Serra, 6 pátios e 14 chegadas). Os nomes de operadoras são fictícios.

| Requisito | Tela | Destaques |
|---|---|---|
| RF010 | `RailPeraScreen` | Topologia da pera em `Canvas` com rota alinhada pelos AMVs e grade horária de 24 h por moega (toque para criar/editar janelas). |
| RF011 | `RailBranchesScreen` | Diagrama dos AMVs até as moegas, comutação de chaves com intertravamento e gestão do status das moegas. |
| RF012 | `RailAxesScreen` | Eixos da Serra com perfil altimétrico, utilização diária e pátios de triagem com ocupação. |
| RF013 | `RailLocomotivesScreen` | CRUD de locomotivas com filtro por status e alerta de revisão preventiva. |
| RF014 | `WagonsManagementModal` | Modal em tela cheia para cadastro de vagões e checklist de inspeção (freios, rodeiros, engates, escotilhas). |
| RF015 | `RailAllocationScreen` | Composições (trens): locomotivas, alocação/liberação de vagões, medidores de tração e comprimento. |
| RF016 | `RailArrivalsScreen` | Linha do tempo e lista por dia das chegadas de locomotivas, com avanço de status. |

### Regras de negócio ferroviárias (`RailModels.kt` / `RailViewModel.kt`)
- **RN008 (Anti-sobreposição na moega da pera):** janelas `[início, fim)` da mesma moega não podem se sobrepor; moega em manutenção não recebe trens.
- **RN009 (Intertravamento de AMV):** AMV travado, ou que dá acesso a moega descarregando, não pode ser comutado.
- **RN010 (Código de vagão):** formato `AAA 000000-0` e unicidade.
- **RN011 (Vagão alocável):** somente vagões `Apto` na inspeção e livres; reprovação na inspeção libera o vagão da composição.
- **RN012 (Bitola):** vagões e locomotivas da composição com bitola compatível (bitola mista aceita ambas).
- **RN013 (Tração e comprimento):** peso bruto ≤ tração somada das locomotivas e comprimento ≤ 1.500 m (linha útil da pera).
- **RN014 (Locomotiva indisponível):** locomotivas em manutenção/inspeção não compõem trens nem são programadas para chegada.
- **RN015 (Número de frota):** 4 dígitos e único.
- **RN016 (Intervalo entre chegadas):** mínimo de 12 h entre chegadas da mesma locomotiva.

Testes em `app/src/test/java/com/example/navy/RailBusinessRulesTest.kt`.

---

## Arquitetura do Projeto

O aplicativo segue o padrão **MVVM (Model-View-ViewModel)** com **Fluxo Unidirecional de Dados (UDF)** e **State Hoisting**:

```text
app/src/main/java/com/example/navy/
├── MainActivity.kt                      # Scaffold, TopAppBar, ModalNavigationDrawer e roteamento
├── data/
│   ├── model/
│   │   ├── PortModels.kt                # Modelos de domínio, enums e validações RN001/RN002/RN004
│   │   └── RailModels.kt                # Modelos ferroviários e regras RN008–RN016
│   └── local/
│       ├── SantosPortDefaultData.kt     # Massa de dados mocados (60 berços, 3 tábuas, 30 navios, cargas)
│       └── FipsRailDefaultData.kt       # Massa ferroviária mocada (FIPS, pera, Serra)
└── ui/
    ├── MainViewModel.kt                 # Estado reativo centralizado e regras CRUD em memória
    ├── RailViewModel.kt                 # Estado do Módulo Ferroviário (RF010–RF016)
    ├── navigation/
    │   └── Screen.kt                    # Sealed class das rotas de navegação
    ├── components/
    │   ├── AppDrawer.kt                 # Gaveta lateral com indicador de Modo Mockado
    │   ├── ShipMooringDialog.kt         # Modal de atracação com validação RN001/RN002/RN004
    │   ├── WagonsManagementModal.kt     # Cadastro e inspeção de vagões (RF014)
    │   └── ConfirmDeleteDialog.kt       # Diálogo de confirmação de exclusão
    ├── screens/
    │   ├── port/
    │   │   ├── LineupScreen.kt          # Visão panorâmica + Canvas 30 dias + drag/resize
    │   │   ├── PortBerthsScreen.kt      # Gestão dos 60 berços
    │   │   ├── PortCargosScreen.kt      # Catálogo de cargas
    │   │   ├── PortShipsScreen.kt       # Catálogo de navios (IMO)
    │   │   ├── PortTidesScreen.kt       # Tábuas de marés (30 min)
    │   │   └── PortArrivalsScreen.kt    # Programação geral de atracações (RF009)
    │   ├── rail/
    │   │   ├── RailPeraScreen.kt        # Pera FIPS + grade horária (RF010)
    │   │   ├── RailBranchesScreen.kt    # Moegas e AMVs (RF011)
    │   │   ├── RailAxesScreen.kt        # Eixos da Serra e pátios (RF012)
    │   │   ├── RailLocomotivesScreen.kt # Locomotivas (RF013)
    │   │   ├── RailAllocationScreen.kt  # Composições e vagões (RF015)
    │   │   └── RailArrivalsScreen.kt    # Chegada de locomotivas (RF016)
    │   └── settings/
    │       └── SettingsScreen.kt        # Tema escuro/claro e reset dos dados mocados
    └── theme/
        ├── Color.kt                     # Paleta Navy Dark / Light + cores RN005
        ├── Theme.kt                     # NavyTheme
        └── Type.kt                      # Tipografia Material 3
```

---

## Como Abrir e Executar

1. Clone este repositório ou abra a pasta `Navy` no **Android Studio** (Android Gradle Plugin `9.4.1`, `minSdk 28`, `compileSdk 37`).
2. Aguarde a sincronização do Gradle (o projeto já inclui `android.overridePathCheck=true` no `gradle.properties` para compatibilidade com caminhos no Windows).
3. Execute o módulo `:app` em um **Emulador Android (API 28+)** ou dispositivo físico.
4. Por ser uma entrega de front-end com dados mocados, **não é necessário subir banco PostgreSQL ou servidor Spring Boot** nesta etapa.

### Testes Unitários Inclusos
Os testes das regras de negócio (`RN001`, `RN002`, `RN004`, `RN007` e integridade da massa mocada) encontram-se em:
- `app/src/test/java/com/example/navy/LineupBusinessRulesTest.kt`

---

## Próximas Etapas Previstas no DERS
- Integração REST (`OkHttp + Gson + Coroutines`) com o `LineupBackend`.
- Implementação do módulo **Rodoviário (Gantt 180 Docas e Agendamentos de 15 min)**.
