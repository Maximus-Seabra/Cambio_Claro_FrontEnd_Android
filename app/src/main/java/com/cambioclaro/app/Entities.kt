package com.cambioclaro.app

import com.google.gson.JsonObject

// Descrição das entidades da API. As telas de lista, detalhe e formulário são
// geradas a partir daqui (mesma ideia da versão Web).

enum class FieldType { TEXT, EMAIL, NUMBER, DATE, MULTILINE, SELECT, REF }

enum class Fmt { NONE, MONEY, RATE, PERCENT, DECIMAL, DATETIME }

data class Field(
    val name: String,
    val label: String,
    val type: FieldType,
    val required: Boolean = true,
    val ref: String? = null,                          // recurso referenciado (type = REF)
    val options: List<Pair<String, String>> = emptyList(), // valor -> rótulo (type = SELECT)
    val fmt: Fmt = Fmt.NONE,
    val readOnly: Boolean = false,                    // calculado pelo servidor: só exibição
    val hint: String? = null
)

data class EntityDef(
    val key: String,            // também é o caminho na API: /api/{key}
    val title: String,
    val singular: String,
    val description: String,
    val fields: List<Field>,
    val titleOf: (JsonObject) -> String,
    val subtitleOf: (JsonObject) -> String
)

/* ---------- Ajudas para ler JSON com segurança ---------- */

fun JsonObject.s(name: String): String =
    get(name)?.takeIf { !it.isJsonNull }?.asString ?: ""

fun JsonObject.d(name: String): Double =
    get(name)?.takeIf { !it.isJsonNull }?.asDouble ?: 0.0

fun JsonObject.o(name: String): JsonObject? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject

fun JsonObject.id(): Long = get("id")?.asLong ?: 0L

/* ---------- Definições ---------- */

val FORMAS_PAGAMENTO = listOf(
    "ESPECIE" to "Espécie",
    "CARTAO" to "Cartão",
    "CONTA_GLOBAL" to "Conta global"
)

val ENTITIES: List<EntityDef> = listOf(
    EntityDef(
        key = "usuarios",
        title = "Usuários",
        singular = "usuário",
        description = "Pessoas que fazem simulações e metas",
        fields = listOf(
            Field("nome", "Nome", FieldType.TEXT),
            Field("email", "E-mail", FieldType.EMAIL)
        ),
        titleOf = { it.s("nome") },
        subtitleOf = { it.s("email") }
    ),
    EntityDef(
        key = "moedas",
        title = "Moedas",
        singular = "moeda",
        description = "Dólar, euro e outras moedas",
        fields = listOf(
            Field("codigo", "Código (ex.: USD)", FieldType.TEXT, hint = "3 letras"),
            Field("nome", "Nome", FieldType.TEXT),
            Field("simbolo", "Símbolo (ex.: US$)", FieldType.TEXT)
        ),
        titleOf = { "${it.s("codigo")} – ${it.s("nome")}" },
        subtitleOf = { "Símbolo: ${it.s("simbolo")}" }
    ),
    EntityDef(
        key = "cotacoes",
        title = "Cotações",
        singular = "cotação",
        description = "Histórico de preços das moedas",
        fields = listOf(
            Field("moeda", "Moeda", FieldType.REF, ref = "moedas"),
            Field("valorCompra", "Valor de compra (R$)", FieldType.NUMBER, fmt = Fmt.RATE),
            Field("valorVenda", "Valor de venda (R$)", FieldType.NUMBER, fmt = Fmt.RATE),
            Field("dataCotacao", "Data da cotação", FieldType.DATE, hint = "dd/mm/aaaa")
        ),
        titleOf = { "${it.o("moeda")?.s("codigo") ?: "?"} em ${Formatters.isoToBr(it.s("dataCotacao"))}" },
        subtitleOf = {
            "Compra ${Formatters.rate(it.d("valorCompra"))} · Venda ${Formatters.rate(it.d("valorVenda"))}"
        }
    ),
    EntityDef(
        key = "simulacoes",
        title = "Simulações",
        singular = "simulação",
        description = "Quanto custa comprar moeda (cotação + spread + IOF)",
        fields = listOf(
            Field("usuario", "Usuário", FieldType.REF, ref = "usuarios"),
            Field("moeda", "Moeda", FieldType.REF, ref = "moedas"),
            Field("formaPagamento", "Forma de pagamento", FieldType.SELECT, options = FORMAS_PAGAMENTO),
            Field("valorMoeda", "Quantia em moeda estrangeira", FieldType.NUMBER, fmt = Fmt.DECIMAL),
            Field(
                "spreadPercentual", "Spread da instituição (%) – opcional", FieldType.NUMBER,
                required = false, fmt = Fmt.PERCENT
            ),
            // Calculados pelo servidor
            Field("cotacaoUtilizada", "Cotação utilizada", FieldType.NUMBER, readOnly = true, fmt = Fmt.RATE),
            Field("valorSemTaxas", "Valor sem taxas", FieldType.NUMBER, readOnly = true, fmt = Fmt.MONEY),
            Field("valorSpread", "Spread", FieldType.NUMBER, readOnly = true, fmt = Fmt.MONEY),
            Field("iofPercentual", "Alíquota de IOF", FieldType.NUMBER, readOnly = true, fmt = Fmt.PERCENT),
            Field("valorIof", "IOF", FieldType.NUMBER, readOnly = true, fmt = Fmt.MONEY),
            Field("totalReais", "Total a pagar", FieldType.NUMBER, readOnly = true, fmt = Fmt.MONEY),
            Field("dataSimulacao", "Data da simulação", FieldType.TEXT, readOnly = true, fmt = Fmt.DATETIME)
        ),
        titleOf = {
            "${Formatters.decimal(it.d("valorMoeda"))} ${it.o("moeda")?.s("codigo") ?: ""} (${it.o("usuario")?.s("nome") ?: ""})"
        },
        subtitleOf = {
            val forma = FORMAS_PAGAMENTO.firstOrNull { f -> f.first == it.s("formaPagamento") }?.second ?: ""
            "$forma · Total ${Formatters.money(it.d("totalReais"))}"
        }
    ),
    EntityDef(
        key = "metas",
        title = "Metas de viagem",
        singular = "meta de viagem",
        description = "Planeje quanto precisa juntar",
        fields = listOf(
            Field("usuario", "Usuário", FieldType.REF, ref = "usuarios"),
            Field("moeda", "Moeda", FieldType.REF, ref = "moedas"),
            Field("destino", "Destino", FieldType.TEXT),
            Field("valorMeta", "Meta (em moeda estrangeira)", FieldType.NUMBER, fmt = Fmt.DECIMAL),
            Field(
                "valorGuardadoReais", "Já guardado (R$) – opcional", FieldType.NUMBER,
                required = false, fmt = Fmt.MONEY
            ),
            Field("dataViagem", "Data da viagem", FieldType.DATE, hint = "dd/mm/aaaa")
        ),
        titleOf = { "${it.s("destino")} (${it.o("usuario")?.s("nome") ?: ""})" },
        subtitleOf = {
            "Meta ${Formatters.decimal(it.d("valorMeta"))} ${it.o("moeda")?.s("codigo") ?: ""} · " +
                "Viagem em ${Formatters.isoToBr(it.s("dataViagem"))}"
        }
    ),
    EntityDef(
        key = "artigos",
        title = "Aprenda sobre câmbio",
        singular = "artigo",
        description = "Perguntas e respostas sobre câmbio",
        fields = listOf(
            Field("pergunta", "Pergunta", FieldType.TEXT),
            Field("categoria", "Categoria", FieldType.TEXT),
            Field("resposta", "Resposta", FieldType.MULTILINE)
        ),
        titleOf = { it.s("pergunta") },
        subtitleOf = { it.s("categoria") }
    )
)

fun entityOf(key: String): EntityDef = ENTITIES.first { it.key == key }

/** Texto legível de um campo do registro, conforme o tipo. */
fun displayValue(f: Field, item: JsonObject): String {
    val v = item.get(f.name)
    if (v == null || v.isJsonNull) return "—"
    return when (f.type) {
        FieldType.REF ->
            if (v.isJsonObject) entityOf(f.ref!!).titleOf(v.asJsonObject) else "—"
        FieldType.SELECT ->
            f.options.firstOrNull { it.first == v.asString }?.second ?: v.asString
        FieldType.DATE -> Formatters.isoToBr(v.asString)
        else -> when (f.fmt) {
            Fmt.MONEY -> Formatters.money(v.asDouble)
            Fmt.RATE -> Formatters.rate(v.asDouble)
            Fmt.PERCENT -> Formatters.percent(v.asDouble)
            Fmt.DECIMAL -> Formatters.decimal(v.asDouble)
            Fmt.DATETIME -> Formatters.dateTime(v.asString)
            Fmt.NONE -> v.asString
        }
    }
}

/** Valor inicial (texto) de um campo ao editar um registro existente. */
fun initialText(f: Field, item: JsonObject): String {
    val v = item.get(f.name)
    if (v == null || v.isJsonNull) return ""
    return when (f.type) {
        FieldType.REF -> if (v.isJsonObject) v.asJsonObject.id().toString() else ""
        FieldType.DATE -> Formatters.isoToBr(v.asString)
        FieldType.NUMBER -> v.asBigDecimal.stripTrailingZeros().toPlainString()
        else -> v.asString
    }
}
