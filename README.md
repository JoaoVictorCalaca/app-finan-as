# Finanças

App Android de finanças pessoais: receitas, despesas, gráficos e (na v0.2) widgets na tela inicial.
Protótipos das telas: https://claude.ai/artifact/EMpdaSafZtjXf7EVmTxweK

## Stack

Kotlin · Jetpack Compose (Material 3) · Room · DataStore · Navigation Compose.
Sem framework de injeção: as dependências ficam em `AppContainer` (`FinanceApp.kt`).
Gráficos desenhados com `Canvas`, sem biblioteca, para reaproveitar a mesma lógica nos widgets.

## Estrutura

```
app/src/main/java/com/financaspessoais/app/
├─ data/        Room (entidades, DAOs, categorias padrão), repositórios, preferências
├─ domain/      Money (centavos ↔ texto) e Summaries (totais, fatias, meses) — testados
└─ ui/          tema, componentes, gráficos e uma pasta por tela
```

Valores sempre em centavos (`Long`). O sinal vem do tipo (receita ou despesa).

## Rodar

Requisitos: JDK 17 ou mais novo e Android SDK (platform 35). O jeito mais simples é o Android Studio:
abra esta pasta, espere o Gradle sincronizar e rode no emulador ou no celular.

Pela linha de comando, com `ANDROID_HOME` apontando para o SDK:

```
./gradlew testDebugUnitTest   # testes de domain/
./gradlew assembleDebug       # APK em app/build/outputs/apk/debug/
```

## Fases

- **v0.1 (este código):** lançamentos (criar, editar, duplicar, excluir, filtrar, buscar), categorias e contas,
  Início, Relatórios, tema claro/escuro.
- **v0.2:** widgets (resumo, categorias, evolução, lançamento rápido) com Jetpack Glance.
- **v0.3:** recorrências, orçamentos, backup e CSV, transferência entre contas.
