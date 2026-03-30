package com.lanchonetadarita

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

// ============================================================================
// LANCHONETE DA RITA - Sistema de Gerenciamento de Pedidos
// Desenvolvido para a Lanchonete da Rita - Calçadão de Itaguaí, RJ
// ============================================================================

// --- MODELOS DE DADOS ---

data class Produto(
    val id: String = UUID.randomUUID().toString(),
    val nome: String = "",
    val preco: Double = 0.0,
    val categoria: String = "Lanche"
)

data class ItemPedido(
    val produto: Produto = Produto(),
    val quantidade: Int = 1,
    val observacao: String = ""
) {
    val subtotal: Double get() = produto.preco * quantidade
}

data class Pedido(
    val id: String = UUID.randomUUID().toString(),
    val numero: Int = 0,
    val nomeCliente: String = "",
    val itens: List<Map<String, Any>> = emptyList(),
    val total: Double = 0.0,
    val status: String = "Pendente", // Pendente, Em Preparo, Pronto, Entregue, Cancelado
    val dataCriacao: Long = System.currentTimeMillis(),
    val dataFinalizacao: Long? = null
)

// --- CORES DO TEMA ---

val AmareloRita = Color(0xFFFFC107)
val AmareloRitaEscuro = Color(0xFFFFA000)
val VermelhoRita = Color(0xFFE53935)
val VerdeRita = Color(0xFF43A047)
val AzulRita = Color(0xFF1E88E5)
val CinzaClaro = Color(0xFFF5F5F5)
val CinzaTexto = Color(0xFF616161)

// --- ACTIVITY PRINCIPAL ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            LanchonetaDaRitaApp()
        }
    }
}

// --- TELA PRINCIPAL - NAVEGAÇÃO ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanchonetaDaRitaApp() {
    var telaAtual by remember { mutableStateOf("pedidos") }
    var pedidos by remember { mutableStateOf(listOf<Pedido>()) }
    var contadorPedido by remember { mutableIntStateOf(1) }
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    // Cardápio padrão da lanchonete
    val cardapio = remember {
        listOf(
            // Lanches
            Produto(nome = "X-Burger", preco = 12.00, categoria = "Lanche"),
            Produto(nome = "X-Salada", preco = 14.00, categoria = "Lanche"),
            Produto(nome = "X-Bacon", preco = 16.00, categoria = "Lanche"),
            Produto(nome = "X-Tudo", preco = 20.00, categoria = "Lanche"),
            Produto(nome = "X-Egg", preco = 13.00, categoria = "Lanche"),
            Produto(nome = "Misto Quente", preco = 8.00, categoria = "Lanche"),
            Produto(nome = "Cachorro-Quente", preco = 10.00, categoria = "Lanche"),
            Produto(nome = "Bauru", preco = 11.00, categoria = "Lanche"),
            // Bebidas
            Produto(nome = "Refrigerante Lata", preco = 5.00, categoria = "Bebida"),
            Produto(nome = "Refrigerante 600ml", preco = 7.00, categoria = "Bebida"),
            Produto(nome = "Suco Natural", preco = 8.00, categoria = "Bebida"),
            Produto(nome = "Água Mineral", preco = 3.00, categoria = "Bebida"),
            Produto(nome = "Café", preco = 3.50, categoria = "Bebida"),
            Produto(nome = "Vitamina", preco = 9.00, categoria = "Bebida"),
            // Porções
            Produto(nome = "Batata Frita", preco = 15.00, categoria = "Porção"),
            Produto(nome = "Porção de Calabresa", preco = 18.00, categoria = "Porção"),
            Produto(nome = "Porção Mista", preco = 22.00, categoria = "Porção"),
            Produto(nome = "Pastel", preco = 7.00, categoria = "Porção"),
            Produto(nome = "Coxinha", preco = 6.00, categoria = "Porção"),
            Produto(nome = "Empada", preco = 5.50, categoria = "Porção"),
        )
    }

    // Carregar pedidos do Firebase
    LaunchedEffect(Unit) {
        db.collection("pedidos")
            .orderBy("dataCriacao", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val listaPedidos = snapshot.documents.mapNotNull { doc ->
                        try {
                            Pedido(
                                id = doc.id,
                                numero = (doc.getLong("numero") ?: 0).toInt(),
                                nomeCliente = doc.getString("nomeCliente") ?: "",
                                itens = (doc.get("itens") as? List<Map<String, Any>>) ?: emptyList(),
                                total = doc.getDouble("total") ?: 0.0,
                                status = doc.getString("status") ?: "Pendente",
                                dataCriacao = doc.getLong("dataCriacao") ?: 0L,
                                dataFinalizacao = doc.getLong("dataFinalizacao")
                            )
                        } catch (e: Exception) { null }
                    }
                    pedidos = listaPedidos
                    val maxNum = listaPedidos.maxOfOrNull { it.numero } ?: 0
                    contadorPedido = maxNum + 1
                }
            }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AmareloRitaEscuro,
            onPrimary = Color.White,
            secondary = VermelhoRita,
            surface = Color.White,
            background = CinzaClaro
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Fastfood,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Lanchonete da Rita",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    "Sistema de Pedidos",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AmareloRitaEscuro,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = telaAtual == "pedidos",
                        onClick = { telaAtual = "pedidos" },
                        icon = { Icon(Icons.Default.ListAlt, contentDescription = "Pedidos") },
                        label = { Text("Pedidos") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmareloRitaEscuro,
                            selectedTextColor = AmareloRitaEscuro
                        )
                    )
                    NavigationBarItem(
                        selected = telaAtual == "novo",
                        onClick = { telaAtual = "novo" },
                        icon = { Icon(Icons.Default.AddCircle, contentDescription = "Novo") },
                        label = { Text("Novo Pedido") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmareloRitaEscuro,
                            selectedTextColor = AmareloRitaEscuro
                        )
                    )
                    NavigationBarItem(
                        selected = telaAtual == "cardapio",
                        onClick = { telaAtual = "cardapio" },
                        icon = { Icon(Icons.Default.MenuBook, contentDescription = "Cardápio") },
                        label = { Text("Cardápio") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmareloRitaEscuro,
                            selectedTextColor = AmareloRitaEscuro
                        )
                    )
                    NavigationBarItem(
                        selected = telaAtual == "historico",
                        onClick = { telaAtual = "historico" },
                        icon = { Icon(Icons.Default.Assessment, contentDescription = "Histórico") },
                        label = { Text("Vendas") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmareloRitaEscuro,
                            selectedTextColor = AmareloRitaEscuro
                        )
                    )
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (telaAtual) {
                    "pedidos" -> TelaPedidos(
                        pedidos = pedidos.filter { it.status != "Entregue" && it.status != "Cancelado" },
                        onAtualizarStatus = { pedido, novoStatus ->
                            val dados = mutableMapOf<String, Any>("status" to novoStatus)
                            if (novoStatus == "Entregue" || novoStatus == "Cancelado") {
                                dados["dataFinalizacao"] = System.currentTimeMillis()
                            }
                            db.collection("pedidos").document(pedido.id)
                                .update(dados)
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Pedido #${pedido.numero} → $novoStatus", Toast.LENGTH_SHORT).show()
                                }
                        }
                    )
                    "novo" -> TelaNovoPedido(
                        cardapio = cardapio,
                        numeroPedido = contadorPedido,
                        onSalvarPedido = { nomeCliente, itens ->
                            val total = itens.sumOf {
                                (it["preco"] as Double) * (it["quantidade"] as Int)
                            }
                            val pedidoMap = hashMapOf(
                                "numero" to contadorPedido,
                                "nomeCliente" to nomeCliente,
                                "itens" to itens,
                                "total" to total,
                                "status" to "Pendente",
                                "dataCriacao" to System.currentTimeMillis(),
                                "dataFinalizacao" to null
                            )
                            db.collection("pedidos")
                                .add(pedidoMap)
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Pedido #$contadorPedido criado!", Toast.LENGTH_SHORT).show()
                                    contadorPedido++
                                    telaAtual = "pedidos"
                                }
                                .addOnFailureListener {
                                    Toast.makeText(context, "Erro ao salvar pedido", Toast.LENGTH_SHORT).show()
                                }
                        }
                    )
                    "cardapio" -> TelaCardapio(cardapio = cardapio)
                    "historico" -> TelaHistorico(
                        pedidos = pedidos.filter { it.status == "Entregue" || it.status == "Cancelado" }
                    )
                }
            }
        }
    }
}

// --- TELA DE PEDIDOS (FILA) ---

@Composable
fun TelaPedidos(
    pedidos: List<Pedido>,
    onAtualizarStatus: (Pedido, String) -> Unit
) {
    if (pedidos.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = VerdeRita.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Nenhum pedido na fila!",
                    fontSize = 18.sp,
                    color = CinzaTexto
                )
                Text(
                    "Crie um novo pedido para começar",
                    fontSize = 14.sp,
                    color = CinzaTexto.copy(alpha = 0.6f)
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Resumo no topo
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AmareloRitaEscuro.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResumoItem("Pendentes", pedidos.count { it.status == "Pendente" }, VermelhoRita)
                        ResumoItem("Preparando", pedidos.count { it.status == "Em Preparo" }, AmareloRitaEscuro)
                        ResumoItem("Prontos", pedidos.count { it.status == "Pronto" }, VerdeRita)
                    }
                }
            }

            items(pedidos.sortedBy {
                when (it.status) {
                    "Pronto" -> 0
                    "Em Preparo" -> 1
                    "Pendente" -> 2
                    else -> 3
                }
            }) { pedido ->
                CartaoPedido(
                    pedido = pedido,
                    onAtualizarStatus = onAtualizarStatus
                )
            }
        }
    }
}

@Composable
fun ResumoItem(label: String, quantidade: Int, cor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$quantidade",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(label, fontSize = 12.sp, color = CinzaTexto)
    }
}

@Composable
fun CartaoPedido(
    pedido: Pedido,
    onAtualizarStatus: (Pedido, String) -> Unit
) {
    val corStatus = when (pedido.status) {
        "Pendente" -> VermelhoRita
        "Em Preparo" -> AmareloRitaEscuro
        "Pronto" -> VerdeRita
        else -> CinzaTexto
    }
    val proximoStatus = when (pedido.status) {
        "Pendente" -> "Em Preparo"
        "Em Preparo" -> "Pronto"
        "Pronto" -> "Entregue"
        else -> null
    }
    val iconeStatus = when (pedido.status) {
        "Pendente" -> Icons.Default.HourglassEmpty
        "Em Preparo" -> Icons.Default.LocalFireDepartment
        "Pronto" -> Icons.Default.DoneAll
        else -> Icons.Default.CheckCircle
    }
    val sdf = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
    val formatoMoeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    var expandido by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandido = !expandido },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Cabeçalho
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(corStatus.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "#${pedido.numero}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = corStatus
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            pedido.nomeCliente.ifEmpty { "Cliente" },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        Text(
                            sdf.format(Date(pedido.dataCriacao)),
                            fontSize = 12.sp,
                            color = CinzaTexto
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(pedido.status, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        },
                        icon = {
                            Icon(iconeStatus, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = corStatus.copy(alpha = 0.12f),
                            labelColor = corStatus,
                            iconContentColor = corStatus
                        ),
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            enabled = true,
                            borderColor = corStatus.copy(alpha = 0.3f)
                        )
                    )
                    Text(
                        formatoMoeda.format(pedido.total),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = VerdeRita
                    )
                }
            }

            // Itens expandidos
            AnimatedVisibility(visible = expandido) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = CinzaClaro)
                    Spacer(Modifier.height(8.dp))
                    Text("Itens do pedido:", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = CinzaTexto)
                    Spacer(Modifier.height(4.dp))
                    pedido.itens.forEach { item ->
                        val nomeItem = item["nome"] as? String ?: ""
                        val qtd = (item["quantidade"] as? Number)?.toInt() ?: 1
                        val preco = (item["preco"] as? Number)?.toDouble() ?: 0.0
                        val obs = item["observacao"] as? String ?: ""
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${qtd}x $nomeItem", fontSize = 14.sp)
                            Text(formatoMoeda.format(preco * qtd), fontSize = 14.sp, color = CinzaTexto)
                        }
                        if (obs.isNotEmpty()) {
                            Text("   ↳ $obs", fontSize = 12.sp, color = CinzaTexto.copy(alpha = 0.7f))
                        }
                    }
                }
            }

            // Botões de ação
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (proximoStatus != null) {
                    Button(
                        onClick = { onAtualizarStatus(pedido, proximoStatus) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = corStatus),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(proximoStatus, fontSize = 13.sp)
                    }
                }
                if (pedido.status != "Pronto") {
                    OutlinedButton(
                        onClick = { onAtualizarStatus(pedido, "Cancelado") },
                        modifier = if (proximoStatus != null) Modifier else Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VermelhoRita)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancelar", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// --- TELA DE NOVO PEDIDO ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaNovoPedido(
    cardapio: List<Produto>,
    numeroPedido: Int,
    onSalvarPedido: (String, List<Map<String, Any>>) -> Unit
) {
    var nomeCliente by remember { mutableStateOf("") }
    var itensSelecionados by remember { mutableStateOf(listOf<ItemPedido>()) }
    var categoriaSelecionada by remember { mutableStateOf("Lanche") }
    var mostrarObservacao by remember { mutableStateOf<String?>(null) }
    var observacaoTexto by remember { mutableStateOf("") }

    val categorias = listOf("Lanche", "Bebida", "Porção")
    val produtosFiltrados = cardapio.filter { it.categoria == categoriaSelecionada }
    val total = itensSelecionados.sumOf { it.subtotal }
    val formatoMoeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Cabeçalho do pedido
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AmareloRitaEscuro.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Novo Pedido #$numeroPedido",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = AmareloRitaEscuro
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nomeCliente,
                    onValueChange = { nomeCliente = it },
                    label = { Text("Nome do Cliente (opcional)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Seletor de categoria
        Text("Cardápio", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categorias.forEach { categoria ->
                FilterChip(
                    selected = categoriaSelecionada == categoria,
                    onClick = { categoriaSelecionada = categoria },
                    label = { Text(categoria) },
                    leadingIcon = if (categoriaSelecionada == categoria) {
                        { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmareloRitaEscuro.copy(alpha = 0.15f),
                        selectedLabelColor = AmareloRitaEscuro
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Lista de produtos
        produtosFiltrados.forEach { produto ->
            val itemExistente = itensSelecionados.find { it.produto.nome == produto.nome }
            val quantidade = itemExistente?.quantidade ?: 0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (quantidade > 0) AmareloRitaEscuro.copy(alpha = 0.06f) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(produto.nome, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(
                            formatoMoeda.format(produto.preco),
                            fontSize = 13.sp,
                            color = VerdeRita,
                            fontWeight = FontWeight.SemiBold
                        )
                        // Mostrar observação se existir
                        if (itemExistente?.observacao?.isNotEmpty() == true) {
                            Text(
                                "Obs: ${itemExistente.observacao}",
                                fontSize = 11.sp,
                                color = CinzaTexto.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Botão de observação
                        if (quantidade > 0) {
                            IconButton(
                                onClick = {
                                    mostrarObservacao = produto.nome
                                    observacaoTexto = itemExistente?.observacao ?: ""
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Observação",
                                    modifier = Modifier.size(16.dp),
                                    tint = CinzaTexto
                                )
                            }
                        }

                        // Controle de quantidade
                        if (quantidade > 0) {
                            IconButton(
                                onClick = {
                                    itensSelecionados = if (quantidade == 1) {
                                        itensSelecionados.filter { it.produto.nome != produto.nome }
                                    } else {
                                        itensSelecionados.map {
                                            if (it.produto.nome == produto.nome)
                                                it.copy(quantidade = it.quantidade - 1)
                                            else it
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(VermelhoRita.copy(alpha = 0.1f))
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Remover", tint = VermelhoRita, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                "$quantidade",
                                modifier = Modifier.padding(horizontal = 12.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                        IconButton(
                            onClick = {
                                itensSelecionados = if (itemExistente != null) {
                                    itensSelecionados.map {
                                        if (it.produto.nome == produto.nome)
                                            it.copy(quantidade = it.quantidade + 1)
                                        else it
                                    }
                                } else {
                                    itensSelecionados + ItemPedido(produto = produto)
                                }
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(VerdeRita.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Adicionar", tint = VerdeRita, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Resumo do pedido
        if (itensSelecionados.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Resumo do Pedido", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = CinzaClaro)
                    Spacer(Modifier.height(8.dp))
                    itensSelecionados.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.quantidade}x ${item.produto.nome}", fontSize = 14.sp)
                            Text(formatoMoeda.format(item.subtotal), fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = CinzaClaro)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TOTAL", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            formatoMoeda.format(total),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = VerdeRita
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val itensMap = itensSelecionados.map { item ->
                                mapOf(
                                    "nome" to item.produto.nome,
                                    "preco" to item.produto.preco,
                                    "quantidade" to item.quantidade,
                                    "observacao" to item.observacao
                                )
                            }
                            onSalvarPedido(nomeCliente, itensMap)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeRita),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Confirmar Pedido", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }

    // Dialog de observação
    if (mostrarObservacao != null) {
        AlertDialog(
            onDismissRequest = { mostrarObservacao = null },
            title = { Text("Observação - ${mostrarObservacao}") },
            text = {
                OutlinedTextField(
                    value = observacaoTexto,
                    onValueChange = { observacaoTexto = it },
                    label = { Text("Ex: sem cebola, bem passado...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    itensSelecionados = itensSelecionados.map {
                        if (it.produto.nome == mostrarObservacao)
                            it.copy(observacao = observacaoTexto)
                        else it
                    }
                    mostrarObservacao = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarObservacao = null }) { Text("Cancelar") }
            }
        )
    }
}

// --- TELA DO CARDÁPIO ---

@Composable
fun TelaCardapio(cardapio: List<Produto>) {
    val categorias = cardapio.groupBy { it.categoria }
    val formatoMoeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AmareloRitaEscuro.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = AmareloRitaEscuro
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Cardápio da Rita",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = AmareloRitaEscuro
                    )
                    Text(
                        "${cardapio.size} itens disponíveis",
                        fontSize = 14.sp,
                        color = CinzaTexto
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        categorias.forEach { (categoria, produtos) ->
            item {
                Text(
                    categoria.uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = AmareloRitaEscuro,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            items(produtos) { produto ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val icone = when (produto.categoria) {
                                "Lanche" -> Icons.Default.LunchDining
                                "Bebida" -> Icons.Default.LocalCafe
                                "Porção" -> Icons.Default.Restaurant
                                else -> Icons.Default.Fastfood
                            }
                            Icon(
                                icone,
                                contentDescription = null,
                                tint = AmareloRitaEscuro,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(produto.nome, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            formatoMoeda.format(produto.preco),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = VerdeRita
                        )
                    }
                }
            }
        }
    }
}

// --- TELA DE HISTÓRICO DE VENDAS ---

@Composable
fun TelaHistorico(pedidos: List<Pedido>) {
    val formatoMoeda = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    val sdfHora = SimpleDateFormat("HH:mm", Locale("pt", "BR"))

    val pedidosEntregues = pedidos.filter { it.status == "Entregue" }
    val totalVendas = pedidosEntregues.sumOf { it.total }
    val pedidosCancelados = pedidos.filter { it.status == "Cancelado" }

    // Agrupar por dia
    val pedidosPorDia = pedidosEntregues.groupBy { sdf.format(Date(it.dataCriacao)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Resumo geral
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = VerdeRita.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Assessment,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = VerdeRita
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Resumo de Vendas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${pedidosEntregues.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = VerdeRita
                            )
                            Text("Vendas", fontSize = 12.sp, color = CinzaTexto)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                formatoMoeda.format(totalVendas),
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = VerdeRita
                            )
                            Text("Faturamento", fontSize = 12.sp, color = CinzaTexto)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${pedidosCancelados.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = VermelhoRita
                            )
                            Text("Cancelados", fontSize = 12.sp, color = CinzaTexto)
                        }
                    }
                    if (pedidosEntregues.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Ticket médio: ${formatoMoeda.format(totalVendas / pedidosEntregues.size)}",
                            fontSize = 14.sp,
                            color = CinzaTexto,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Pedidos por dia
        if (pedidosPorDia.isEmpty() && pedidosCancelados.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Nenhuma venda registrada ainda", color = CinzaTexto)
                }
            }
        }

        pedidosPorDia.forEach { (dia, pedidosDoDia) ->
            item {
                Text(
                    dia,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = AmareloRitaEscuro,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(pedidosDoDia) { pedido ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Pedido #${pedido.numero}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "${pedido.nomeCliente.ifEmpty { "Cliente" }} • ${sdfHora.format(Date(pedido.dataCriacao))}",
                                fontSize = 12.sp,
                                color = CinzaTexto
                            )
                            Text(
                                "${pedido.itens.size} item(ns)",
                                fontSize = 12.sp,
                                color = CinzaTexto.copy(alpha = 0.7f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatoMoeda.format(pedido.total),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = VerdeRita
                            )
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = VerdeRita,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cancelados
        if (pedidosCancelados.isNotEmpty()) {
            item {
                Text(
                    "CANCELADOS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = VermelhoRita,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            items(pedidosCancelados) { pedido ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = VermelhoRita.copy(alpha = 0.05f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Pedido #${pedido.numero}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "${pedido.nomeCliente.ifEmpty { "Cliente" }} • ${sdfHora.format(Date(pedido.dataCriacao))}",
                                fontSize = 12.sp,
                                color = CinzaTexto
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatoMoeda.format(pedido.total),
                                fontSize = 14.sp,
                                color = VermelhoRita.copy(alpha = 0.7f)
                            )
                            Icon(
                                Icons.Default.Cancel,
                                contentDescription = null,
                                tint = VermelhoRita,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
