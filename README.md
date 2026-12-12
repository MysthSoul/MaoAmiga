# Mão Amiga

Aplicação Android de apoio a pacientes e cuidadores, desenvolvida no âmbito da unidade curricular de Programação de Dispositivos Móveis da Universidade da Beira Interior — 2026/2027.

**Versão:** 1.0

## Funcionalidades

- Lembretes temporais e geográficos (entrada e saída de zonas).
- Monitorização de localização em segundo plano através de Foreground Service.
- Alarmes, notificações e adiamento de lembretes.
- Mapas OpenStreetMap para escolher e ver os lugares (também no lado do cuidador).
- Histórico e progresso diário.
- Autenticação por PIN e biometria.
- Associação de pacientes e cuidadores por código ou QR.
- Gestão remota de lembretes e alertas ao cuidador.
- Persistência local e funcionamento offline das funcionalidades principais.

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

A aplicação utiliza a arquitetura MVVM com Repository, Room/SQLite para persistência local e Firebase Authentication e Cloud Firestore para autenticação e sincronização remota.

## Instalação e execução

### Pré-requisitos

- Android Studio compatível com AGP 9.4.1.
- Android SDK 35.
- JDK compatível com o Gradle do projeto (recomenda-se o JDK integrado no Android Studio).
- Dispositivo Android 10 ou superior, ou emulador com Google Play Services.

### Configuração

1. Clonar o repositório:

   `git clone https://github.com/MysthSoul/MaoAmiga.git`

2. Abrir o projeto no Android Studio.
3. Colocar o ficheiro `google-services.json` na pasta `app/`.
4. Executar a sincronização Gradle.
5. Selecionar um dispositivo ou emulador.
6. Executar a aplicação através do botão Run.
7. Conceder as permissões de notificações, alarmes e localização necessárias.

## Configuração Firebase

O ficheiro `google-services.json` encontra-se excluído da versão atual do repositório através do `.gitignore` e será facultado ao docente por canal privado.

Deverá ser colocado em:

`app/google-services.json`

As regras de segurança do Cloud Firestore encontram-se no ficheiro `firestore.rules`.

Para utilizar um projeto Firebase próprio, é necessário registar a aplicação Android com o identificador `pt.ubi.pdm.maoamiga`, ativar a autenticação anónima e por email/palavra-passe, criar uma base de dados Firestore e publicar as regras fornecidas.

Para avaliação, deverão ser criados perfis, contas e lembretes fictícios, sem utilizar dados pessoais reais.

Para consultar os dados guardados no projeto Firebase do grupo, o docente pode ser adicionado ao projeto com permissão só de leitura, a pedido por canal privado.

## Testes unitários

Executar no terminal, a partir da raiz do projeto:

**Windows:**

`.\gradlew.bat testDebugUnitTest`

**Linux/macOS:**

`./gradlew testDebugUnitTest`

Resultados obtidos na execução de 12/12/2026:

| Classe | Testes |
|---|---:|
| CalculadoraOcorrenciasTest | 13 |
| AgendaDoDiaTest | 10 |
| SegurancaPinTest | 8 |
| FiltroLembretesTest | 4 |
| ValidacaoTest | 16 |
| ConversorRemotoTest | 9 |
| **Total** | **60** |

**Resultados:** 60 testes aprovados, 0 falhas e 0 testes ignorados.

O relatório de execução é gerado em:

`app/build/reports/tests/testDebugUnitTest/index.html`

## Testes funcionais

- **Paciente:** criar um perfil, configurar um lembrete temporal, confirmar ou adiar o aviso e consultar o histórico.
- **Geolocalização:** criar um lugar, configurar um lembrete de entrada ou saída, permitir a localização em segundo plano e testar a transição com a aplicação minimizada. No emulador, utilizar os controlos de simulação de localização.
- **Cuidador:** criar uma conta num segundo dispositivo ou emulador, associar um paciente por código ou QR e testar a criação remota de lembretes e a receção de alertas.
- **Offline:** desligar a ligação à internet e verificar o funcionamento dos lembretes temporais e da persistência local.

## Limitações

A frequência de atualização da localização e a execução das tarefas em segundo plano estão sujeitas às restrições do Android. O Foreground Service melhora a fiabilidade dos lembretes geográficos, apresentando uma notificação durante a monitorização.

A sincronização remota necessita de ligação à internet.