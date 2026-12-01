@file:OptIn(ExperimentalMaterial3Api::class)

package com.cambioclaro.app

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.gson.JsonObject
import kotlinx.coroutines.launch

/* =====================================================================
 * Estado de carregamento e componentes comuns
 * ===================================================================== */

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Failure(val message: String) : UiState<Nothing>
    data class Ready<T>(val data: T) : UiState<T>
}

@Composable
fun AppScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    snackbar: SnackbarHostState? = null,
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        floatingActionButton = fab,
        content = content
    )
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            if (onRetry != null) {
                OutlinedButton(onClick = onRetry) { Text("Tentar novamente") }
            }
        }
    }
}

/* =====================================================================
 * Tela inicial
 * ===================================================================== */

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    var reload by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val counts = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(reload) {
        loading = true
        error = null
        counts.clear()
        for (def in ENTITIES) {
            try {
                counts[def.key] = ApiClient.list(def.key).size
            } catch (e: ApiException) {
                error = e.message
                break
            }
        }
        loading = false
    }

    AppScaffold("Câmbio Claro") { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Entenda o câmbio e descubra quanto custa, de verdade, comprar moeda estrangeira.",
                style = MaterialTheme.typography.bodyLarge
            )
            val err = error
            if (err != null) ErrorBox(err, onRetry = { reload++ })
            if (loading && err == null) LinearProgressIndicator(Modifier.fillMaxWidth())

            ENTITIES.forEach { def ->
                Card(onClick = { onOpen(def.key) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(def.title, style = MaterialTheme.typography.titleMedium)
                            Text(def.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            counts[def.key]?.toString() ?: "–",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/* =====================================================================
 * Listagem
 * ===================================================================== */

@Composable
fun ListScreen(def: EntityDef, onBack: () -> Unit, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    var state by remember { mutableStateOf<UiState<List<JsonObject>>>(UiState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(def.key, reload) {
        state = UiState.Loading
        state = try {
            UiState.Ready(ApiClient.list(def.key))
        } catch (e: ApiException) {
            UiState.Failure(e.message ?: "Erro ao carregar os dados.")
        }
    }

    AppScaffold(
        title = def.title,
        onBack = onBack,
        fab = {
            FloatingActionButton(onClick = onNew) {
                Icon(Icons.Filled.Add, contentDescription = "Novo cadastro")
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Failure -> Box(Modifier.padding(16.dp)) {
                    ErrorBox(s.message, onRetry = { reload++ })
                }
                is UiState.Ready -> {
                    val all = s.data
                    val q = query.trim().lowercase()
                    val shown = all.filter {
                        q.isEmpty() ||
                            def.titleOf(it).lowercase().contains(q) ||
                            def.subtitleOf(it).lowercase().contains(q)
                    }
                    Column(Modifier.fillMaxSize()) {
                        if (all.isNotEmpty()) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Buscar") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                            )
                        }
                        if (all.isEmpty()) {
                            Text(
                                "Nenhum registro cadastrado. Toque em + para adicionar ${def.singular}.",
                                modifier = Modifier.padding(16.dp)
                            )
                        } else if (shown.isEmpty()) {
                            Text("Nenhum resultado para a busca.", modifier = Modifier.padding(16.dp))
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(shown, key = { it.id() }) { item ->
                                Card(onClick = { onOpen(item.id()) }, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(def.titleOf(item), style = MaterialTheme.typography.titleMedium)
                                        val sub = def.subtitleOf(item)
                                        if (sub.isNotBlank()) {
                                            Text(sub, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* =====================================================================
 * Detalhe (com editar e excluir)
 * ===================================================================== */

@Composable
fun DetailScreen(
    def: EntityDef,
    id: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    var state by remember { mutableStateOf<UiState<JsonObject>>(UiState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(def.key, id, reload) {
        state = UiState.Loading
        state = try {
            UiState.Ready(ApiClient.get(def.key, id))
        } catch (e: ApiException) {
            UiState.Failure(e.message ?: "Erro ao carregar o registro.")
        }
    }

    AppScaffold(title = "Detalhes", onBack = onBack, snackbar = snackbar) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingBox()
                is UiState.Failure -> Box(Modifier.padding(16.dp)) {
                    ErrorBox(s.message, onRetry = { reload++ })
                }
                is UiState.Ready -> {
                    val item = s.data
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Text(def.titleOf(item), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(16.dp))
                        def.fields.forEach { f ->
                            Text(
                                f.label.replace(" – opcional", ""),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(displayValue(f, item), style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(12.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onEdit) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Editar")
                            }
                            Button(
                                onClick = { confirmDelete = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Excluir")
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir registro") },
            text = { Text("Tem certeza de que deseja excluir este registro? Esta ação não pode ser desfeita.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        try {
                            ApiClient.delete(def.key, id)
                            Toast.makeText(context, "Registro excluído com sucesso.", Toast.LENGTH_SHORT).show()
                            onDeleted()
                        } catch (e: ApiException) {
                            snackbar.showSnackbar(e.message ?: "Não foi possível excluir.")
                        }
                    }
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

/* =====================================================================
 * Formulário (cadastro e edição)
 * ===================================================================== */

@Composable
fun FormScreen(def: EntityDef, id: Long?, onBack: () -> Unit, onSaved: () -> Unit) {
    val editable = remember(def.key) { def.fields.filter { !it.readOnly } }
    val values = remember { mutableStateMapOf<String, String>() }
    val errors = remember { mutableStateMapOf<String, String>() }
    val refs = remember { mutableStateMapOf<String, List<JsonObject>>() }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(def.key, id, reload) {
        loading = true
        loadError = null
        try {
            editable.filter { it.type == FieldType.REF }.map { it.ref!! }.distinct()
                .forEach { refs[it] = ApiClient.list(it) }
            if (id != null) {
                val item = ApiClient.get(def.key, id)
                editable.forEach { f -> values[f.name] = initialText(f, item) }
            }
        } catch (e: ApiException) {
            loadError = e.message
        }
        loading = false
    }

    fun avisar(msg: String) {
        scope.launch { snackbar.showSnackbar(msg) }
    }

    fun salvar() {
        errors.clear()
        val body = JsonObject()
        for (f in editable) {
            val raw = (values[f.name] ?: "").trim()
            if (raw.isEmpty()) {
                if (f.required) errors[f.name] = "Campo obrigatório"
                continue
            }
            when (f.type) {
                FieldType.NUMBER -> {
                    val n = raw.replace(',', '.').toDoubleOrNull()
                    if (n == null || n < 0) errors[f.name] = "Número inválido" else body.addProperty(f.name, n)
                }
                FieldType.DATE -> {
                    val iso = Formatters.brToIso(raw)
                    if (iso == null) errors[f.name] = "Data inválida (use dd/mm/aaaa)" else body.addProperty(f.name, iso)
                }
                FieldType.EMAIL -> {
                    if (!Patterns.EMAIL_ADDRESS.matcher(raw).matches()) errors[f.name] = "E-mail inválido"
                    else body.addProperty(f.name, raw)
                }
                FieldType.REF -> body.add(f.name, JsonObject().apply { addProperty("id", raw.toLong()) })
                else -> body.addProperty(f.name, raw)
            }
        }
        if (errors.isNotEmpty()) {
            avisar("Corrija os campos destacados.")
            return
        }
        saving = true
        scope.launch {
            try {
                if (id == null) ApiClient.create(def.key, body) else ApiClient.update(def.key, id, body)
                Toast.makeText(
                    context,
                    if (id == null) "Cadastro realizado com sucesso." else "Alterações salvas com sucesso.",
                    Toast.LENGTH_SHORT
                ).show()
                onSaved()
            } catch (e: ApiException) {
                errors.putAll(e.campos)
                avisar(e.message ?: "Não foi possível salvar.")
            } finally {
                saving = false
            }
        }
    }

    val titulo = if (id == null) "Novo cadastro" else "Editar"

    AppScaffold(title = titulo, onBack = onBack, snackbar = snackbar) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val err = loadError
            val faltando = editable.firstOrNull {
                it.type == FieldType.REF && refs[it.ref!!].isNullOrEmpty()
            }
            when {
                loading -> LoadingBox()
                err != null -> Box(Modifier.padding(16.dp)) { ErrorBox(err, onRetry = { reload++ }) }
                faltando != null -> Box(Modifier.padding(16.dp)) {
                    ErrorBox(
                        "Cadastre ao menos um registro em “${entityOf(faltando.ref!!).title}” antes de continuar.",
                        onRetry = null
                    )
                }
                else -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Campos com * são obrigatórios.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    editable.forEach { f ->
                        FieldInput(
                            f = f,
                            value = values[f.name] ?: "",
                            error = errors[f.name],
                            refList = f.ref?.let { refs[it] } ?: emptyList(),
                            onChange = {
                                values[f.name] = it
                                errors.remove(f.name)
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { salvar() },
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (saving) "Salvando…" else "Salvar") }
                }
            }
        }
    }
}

@Composable
fun FieldInput(
    f: Field,
    value: String,
    error: String?,
    refList: List<JsonObject>,
    onChange: (String) -> Unit
) {
    val label = f.label + if (f.required) " *" else ""
    when (f.type) {
        FieldType.SELECT -> DropdownField(
            label = label,
            selectedText = f.options.firstOrNull { it.first == value }?.second ?: "",
            options = f.options,
            error = error,
            onSelect = onChange
        )
        FieldType.REF -> {
            val opts = refList.map { it.id().toString() to entityOf(f.ref!!).titleOf(it) }
            DropdownField(
                label = label,
                selectedText = opts.firstOrNull { it.first == value }?.second ?: "",
                options = opts,
                error = error,
                onSelect = onChange
            )
        }
        else -> {
            val msg = error ?: f.hint
            OutlinedTextField(
                value = value,
                onValueChange = { novo ->
                    onChange(
                        when (f.type) {
                            FieldType.NUMBER -> novo.filter { c -> c.isDigit() || c == ',' || c == '.' }
                            FieldType.DATE -> novo.filter { c -> c.isDigit() || c == '/' }.take(10)
                            else -> novo
                        }
                    )
                },
                label = { Text(label) },
                singleLine = f.type != FieldType.MULTILINE,
                minLines = if (f.type == FieldType.MULTILINE) 4 else 1,
                isError = error != null,
                supportingText = if (msg != null) {
                    { Text(msg) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = when (f.type) {
                        FieldType.NUMBER -> KeyboardType.Decimal
                        FieldType.DATE -> KeyboardType.Number
                        FieldType.EMAIL -> KeyboardType.Email
                        else -> KeyboardType.Text
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    error: String?,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Box(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedText,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                isError = error != null,
                modifier = Modifier.fillMaxWidth()
            )
            // Área transparente que abre o menu ao tocar no campo
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(role = Role.DropdownList, onClickLabel = "Selecionar $label") {
                        expanded = true
                    }
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (valor, texto) ->
                    DropdownMenuItem(
                        text = { Text(texto) },
                        onClick = {
                            onSelect(valor)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (error != null) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}
