# MãoAmiga


A MãoAmiga é uma aplicação Android desenvolvida para ajudar pessoas a gerir a sua medicação, consultas e tarefas do dia a dia, promovendo a sua autonomia e facilitando o acompanhamento por parte dos cuidadores.

O projeto foi desenvolvido no âmbito da unidade curricular de Programação de Dispositivos Móveis da Universidade da Beira Interior, no ano letivo de 26/27.

**Versão:** 1.0 | **Plataforma:** Android 10 ou superior | **Linguagem:** Java

---

## Principais funcionalidades

### Paciente

- Criação de lembretes por hora ou localização.
- Avisos através de notificações ou alarmes.
- Confirmação e adiamento de lembretes.
- Consulta do histórico e do progresso diário.
- Gestão de lugares através de mapas OpenStreetMap.
- Autenticação por PIN ou impressão digital.
- Funcionamento offline das principais funcionalidades.

### Cuidador

- Associação a pacientes através de código ou QR Code.
- Acompanhamento dos lembretes e do progresso diário.
- Criação e gestão de lembretes à distância.
- Consulta dos lugares associados aos lembretes.
- Receção de alertas quando um lembrete fica sem resposta.

### Localização

A aplicação utiliza geofencing para avisar o paciente quando entra ou sai de uma zona definida.

Para melhorar a fiabilidade destes avisos com a aplicação em segundo plano, é utilizado um Foreground Service enquanto existirem lembretes geográficos ativos.

## Arquitetura

O projeto segue a arquitetura **MVVM (Model-View-ViewModel)** com o padrão Repository, separando a interface, a lógica da aplicação e o acesso aos dados.

A persistência local é realizada através de Room/SQLite. O Firebase Authentication e o Cloud Firestore permitem a autenticação e a comunicação entre pacientes e cuidadores.

Esta abordagem permite que as principais funcionalidades do paciente continuem disponíveis mesmo sem ligação à internet.

## Tecnologias e dependências

| Tecnologia | Versão |
|---|---|
| Java | 11 |
| Android SDK | 35 |
| Android mínimo | 10 (API 29) |
| Android Gradle Plugin | 9.4.1 |
| Gradle | 9.6.0 |
| AppCompat | 1.7.0 |
| AndroidX Activity | 1.9.3 |
| AndroidX Fragment | 1.8.5 |
| Material Components | 1.12.0 |
| ConstraintLayout | 2.2.0 |
| RecyclerView | 1.3.2 |
| AndroidX Lifecycle | 2.8.7 |
| Room | 2.6.1 |
| Firebase BoM | 35.2.0 |
| WorkManager | 2.10.0 |
| Google Play Services Location | 21.3.0 |
| osmdroid | 6.1.20 |
| AndroidX Biometric | 1.1.0 |
| ZXing | 3.5.3 |
| Google Code Scanner | 16.1.0 |
| JUnit | 4.13.2 |

## Instalação e execução

### Pré-requisitos

- Android Studio compatível com AGP 9.4.1.
- Android SDK 35.
- JDK compatível com o Gradle do projeto, preferencialmente o incluído no Android Studio.
- Dispositivo Android 10 ou superior, ou emulador com Google Play Services.

### Executar o projeto

1. Clonar o repositório:

   `git clone https://github.com/MysthSoul/MaoAmiga.git`

2. Abrir o projeto no Android Studio.
3. Colocar o ficheiro `google-services.json` na pasta `app/`.
4. Sincronizar o projeto com o Gradle.
5. Selecionar um dispositivo físico ou emulador.
6. Executar a aplicação através do botão Run.
7. Conceder as permissões de notificações, alarmes e localização quando solicitadas.

## Configuração do Firebase

O ficheiro `google-services.json` está excluído da versão atual do repositório através do `.gitignore` e será disponibilizado ao docente por canal privado.

O ficheiro deverá ser colocado em:

`app/google-services.json`

As regras de segurança do Cloud Firestore estão disponíveis no ficheiro `firestore.rules`, na raiz do repositório.

### Utilização de um projeto Firebase próprio

Caso se pretenda utilizar uma configuração Firebase diferente, é necessário:

1. Criar um projeto na consola Firebase.
2. Registar uma aplicação Android com o identificador `pt.ubi.pdm.maoamiga`.
3. Ativar a autenticação anónima e por email/palavra-passe.
4. Criar uma base de dados Cloud Firestore.
5. Publicar as regras de segurança fornecidas no repositório.
6. Descarregar o ficheiro `google-services.json` e colocá-lo na pasta `app/`.

### Acesso para avaliação

Para testar a aplicação, devem ser utilizados perfis, contas e lembretes fictícios, evitando a introdução de dados pessoais reais.

Caso seja necessário consultar diretamente os dados armazenados no Firebase do grupo, o docente poderá solicitar acesso com permissões de leitura através de um canal privado.

## Testes unitários

Foram realizados 60 testes unitários com JUnit, abrangendo diferentes componentes da lógica da aplicação.

Para executar os testes, utilizar um dos seguintes comandos na raiz do projeto:

**Windows:**

`.\gradlew.bat testDebugUnitTest`

**Linux/macOS:**

`./gradlew testDebugUnitTest`

### Resultados

| Classe de teste | N.º de testes |
|---|---:|
| CalculadoraOcorrenciasTest | 13 |
| AgendaDoDiaTest | 10 |
| SegurancaPinTest | 8 |
| FiltroLembretesTest | 4 |
| ValidacaoTest | 16 |
| ConversorRemotoTest | 9 |
| **Total** | **60** |

Resultados da execução de 12/12/2026:

- **60 testes aprovados**
- **0 falhas**
- **0 testes ignorados**
- **100% de sucesso**

O relatório dos testes é gerado automaticamente em:

`app/build/reports/tests/testDebugUnitTest/index.html`

## Como testar a aplicação

| Cenário | Procedimento |
|---|---|
| Lembretes temporais | Criar um perfil, agendar um lembrete, confirmar ou adiar o aviso e consultar o histórico. |
| Lembretes geográficos | Criar um lugar, configurar um aviso de entrada ou saída e testar a deslocação com a aplicação minimizada. |
| Modo cuidador | Criar uma conta num segundo dispositivo, associar um paciente por código ou QR e testar a gestão remota de lembretes e a receção de alertas. |
| Modo offline | Desligar a ligação à internet e verificar o funcionamento dos lembretes temporais e da persistência local. |

Os lembretes geográficos também podem ser testados através dos controlos de simulação de localização do emulador Android.

## Limitações

- A frequência das atualizações de localização e a execução das tarefas em segundo plano dependem das restrições do sistema Android.
- O Foreground Service apresenta uma notificação permanente enquanto a monitorização da localização está ativa.
- A sincronização entre pacientes e cuidadores necessita de ligação à internet.

