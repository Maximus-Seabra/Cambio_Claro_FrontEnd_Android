# Câmbio Claro – Aplicativo Android

Aplicativo Android nativo (Kotlin + Jetpack Compose) do projeto **Câmbio Claro**. Ele consome a mesma API REST Spring Boot usada pela aplicação Web: o que for cadastrado, editado ou excluído em uma plataforma aparece na outra.

Repositório da API: _colocar o link do repositório Cambio_Claro (API)_
Repositório da Web: _colocar o link do repositório da aplicação Web_

## Integrantes

| Nome | RA |
|------|------------------|
| _Guilherme Souza Dos Santos_ | _172511565_ |
| _Cauã Dolatto Grinfelder_ | _1725110677_ |
| _Caio Luan de Camargo_ | _172514862_ |
| _Maximus Seabra Toledo_ | _1725110650_ |

## Tecnologias

- Kotlin 1.9, Jetpack Compose (Material 3), Navigation Compose
- Retrofit 2 + OkHttp + Gson (requisições HTTP GET, POST, PUT e DELETE)
- Gradle (Kotlin DSL), Android SDK 24 (Android 7.0) ou superior

## Como executar

**Pré-requisitos:** Android Studio (versão recente), JDK 17 (já incluído no Android Studio) e a **API rodando** (veja o README do repositório da API).

1. Abra o Android Studio e escolha **Open**, selecionando a pasta deste projeto (a que contém `settings.gradle.kts`).
2. Aguarde o **Gradle Sync** terminar (precisa de internet na primeira vez). Se o Android Studio sugerir atualizar o plugin do Gradle ou o wrapper, pode aceitar.
3. Confira o endereço da API em `app/src/main/java/com/cambioclaro/app/Api.kt` (constante `API_BASE_URL`):
   - **Emulador Android:** `http://10.0.2.2:8080/` (já é o padrão; `10.0.2.2` é o "localhost" do computador).
   - **Celular físico:** use o IP do computador na rede Wi-Fi, por exemplo `http://192.168.0.10:8080/`. O celular e o computador devem estar na mesma rede e a porta 8080 liberada no firewall.
4. Execute (▶ Run) em um emulador ou celular com depuração USB.

**Primeiro uso:** cadastre um usuário e ao menos uma cotação por moeda antes de fazer simulações.

## Funcionalidades

| Requisito | Onde |
|-----------|------|
| Tela inicial para acesso às funcionalidades | Início: cartões de cada área, com o total de registros |
| Navegação | Tela inicial → listas → detalhe/formulário (botão Voltar na barra) |
| Listagens | Uma lista por entidade, com busca |
| Detalhe | Toque em um item da lista |
| Cadastro | Botão **+** na lista |
| Edição | Botão **Editar** no detalhe |
| Exclusão | Botão **Excluir** no detalhe, com confirmação |
| Feedback visual | Indicadores de carregamento, Toast de sucesso, Snackbar de erro, erros por campo |

Entidades: Usuários, Moedas, Cotações, Simulações, Metas de viagem e Aprenda sobre câmbio (artigos).

## Estrutura

```
app/src/main/java/com/cambioclaro/app/
├── MainActivity.kt   tema e navegação (rotas)
├── Api.kt            Retrofit, endereço da API e tradução de erros
├── Entities.kt       descrição das entidades (campos, títulos, formatação)
├── Format.kt         formatação de moeda, percentuais e datas (pt-BR)
└── Screens.kt        telas: início, lista, detalhe e formulário
```

As telas de lista, detalhe e formulário são geradas a partir de `Entities.kt` (mesma ideia da versão Web).

## Tratamento de erros

- API fora do ar ou sem rede: mensagem clara e botão **Tentar novamente**.
- Validação do servidor: erros exibidos junto ao campo e em aviso na tela.
- Validação local antes de enviar: campos obrigatórios, e-mail, números e datas (dd/mm/aaaa).
- Exclusão de registro em uso por outro cadastro: a API devolve o motivo e o app o exibe.
