package com.example.ad1_andresbellacanet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*MODELOS*/
enum class EstadoCivil { Soltero, Casado, Otros }
enum class GrupoProfesional { Operario, Tecnico, Directivo }

data class DatosEntrada(
    val edad: Int,
    val grupo: GrupoProfesional,
    val salarioBrutoAnual: Double,
    val numPagas: Int,
    val numHijos: Int,
    val estadoCivil: EstadoCivil,
    val gradoDiscapacidad: Int
)

data class Resultados(
    val salarioBruto: Double = 0.0,
    val salarioNetoAnual: Double = 0.0,
    val salarioNetoPorPaga: Double = 0.0,
    val retencionIRPF: Double = 0.0,
    val tipoIRPF: Double = 0.0,
    val deducciones: Double = 0.0
)

/*CÁLCULO SIMULADO DE LA NÓMINA*/
fun calcular(d: DatosEntrada): Resultados {
    val bruto = d.salarioBrutoAnual
    var tipo = when {
        bruto <= 15000 -> 0.02
        bruto <= 22000 -> 0.10
        bruto <= 30000 -> 0.21
        bruto <= 45000 -> 0.30
        else -> 0.35
    }
    if (d.estadoCivil == EstadoCivil.Casado) tipo -= 0.01
    tipo -= (d.numHijos * 0.005).coerceAtMost(0.02)
    if (d.gradoDiscapacidad >= 65) tipo -= 0.04 else if (d.gradoDiscapacidad >= 33) tipo -= 0.02
    if (d.grupo == GrupoProfesional.Directivo) tipo += 0.03
    tipo = tipo.coerceIn(0.0, 0.45)

    val irpf = bruto * tipo
    val deducciones = (if (d.edad < 25 && d.edad != 0) 150.0 else 0.0) + (d.numHijos * 120.0)
    val netoAnual = (bruto - irpf + deducciones).coerceAtLeast(0.0)
    val netoPaga = if (d.numPagas > 0) netoAnual / d.numPagas else netoAnual

    return Resultados(
        salarioBruto = bruto,
        salarioNetoAnual = netoAnual,
        salarioNetoPorPaga = netoPaga,
        retencionIRPF = irpf,
        tipoIRPF = tipo * 100.0,
        deducciones = deducciones
    )
}

/* INICIALIZACIÓN */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

/*VISTAS COMO CLASE ENUM*/
private enum class Screen { Input, Result }

/* APP */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    var screen by remember { mutableStateOf(Screen.Input) }
    var resultados by remember { mutableStateOf(Resultados()) }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (screen == Screen.Input) "Calculadora de salario neto"
                            else "Resultados del cálculo",
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    },
                    navigationIcon = {
                        if (screen == Screen.Result) {
                            IconButton(onClick = { screen = Screen.Input }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        ) { innerPadding ->
            Surface(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                color = MaterialTheme.colorScheme.background
            ) {
                when (screen) {
                    Screen.Input -> InputScreen { datos ->
                        resultados = calcular(datos)
                        screen = Screen.Result
                    }

                    Screen.Result -> {
                        if (resultados != null) {
                            ResultScreen(
                                r = resultados!!,
                                onVolver = { screen = Screen.Input }
                            )
                        } else {
                            screen = Screen.Input
                        }
                    }
                }
            }
        }
    }
}

/* VISTA PETICIÓN DE DATOS*/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputScreen(onCalcular: (DatosEntrada) -> Unit) {
    var edad by rememberSaveable { mutableStateOf("") }
    var salario by rememberSaveable { mutableStateOf("") }
    var numPagas by rememberSaveable { mutableStateOf("") }
    var numHijos by rememberSaveable { mutableStateOf("") }
    var discapacidad by rememberSaveable { mutableStateOf("") }
    var estadoCivil by rememberSaveable { mutableStateOf(EstadoCivil.Soltero) }
    var grupo by rememberSaveable { mutableStateOf(GrupoProfesional.Operario) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = salario,
            onValueChange = { inputtext -> salario = inputtext.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Salario bruto anual (€)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )
        OutlinedTextField(
            value = numPagas,
            onValueChange = { inputtext -> numPagas = inputtext.filter(Char::isDigit) },
            label = { Text("Número de pagas") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = edad,
            onValueChange = { inputtext -> edad = inputtext.filter(Char::isDigit) },
            label = { Text("Edad") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = numHijos,
            onValueChange = { inputtext -> numHijos = inputtext.filter(Char::isDigit) },
            label = { Text("Número de hijos") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = discapacidad,
            onValueChange = { inputtext -> discapacidad = inputtext.filter(Char::isDigit) },
            label = { Text("Grado de discapacidad (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        Text("Estado civil:")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Selector("Soltero", estadoCivil == EstadoCivil.Soltero) { estadoCivil = EstadoCivil.Soltero }
            Selector("Casado", estadoCivil == EstadoCivil.Casado) { estadoCivil = EstadoCivil.Casado }
            Selector("Otros", estadoCivil == EstadoCivil.Otros) { estadoCivil = EstadoCivil.Otros }
        }

        Text("Grupo profesional:")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Selector("Operario", grupo == GrupoProfesional.Operario) { grupo = GrupoProfesional.Operario }
            Selector("Técnico", grupo == GrupoProfesional.Tecnico) { grupo = GrupoProfesional.Tecnico }
            Selector("Directivo", grupo == GrupoProfesional.Directivo) { grupo = GrupoProfesional.Directivo }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val d = DatosEntrada(
                    edad = edad.toIntOrNull() ?: 0,
                    grupo = grupo,
                    salarioBrutoAnual = salario.toDoubleOrNull() ?: 0.0,
                    numPagas = numPagas.toIntOrNull() ?: 0,
                    numHijos = numHijos.toIntOrNull() ?: 0,
                    estadoCivil = estadoCivil,
                    gradoDiscapacidad = discapacidad.toIntOrNull() ?: 0
                )
                onCalcular(d)
            },
            modifier = Modifier.align(Alignment.End)
        ) { Text("Calcular") }
    }
}

@Composable
private fun Selector(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) })
}

/* VISTA DE RESULTADOS */
@Composable
fun ResultScreen(r: Resultados, onVolver: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Resumen de cálculos", fontSize = 22.sp)

        Dato("Salario bruto anual", "€ %.2f".format(r.salarioBruto))
        Dato("Retención IRPF (€/año)", "€ %.2f (%.2f%%)".format(r.retencionIRPF, r.tipoIRPF))
        Dato("Posibles deducciones", "€ %.2f".format(r.deducciones))
        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
        Dato("Salario neto anual", "€ %.2f".format(r.salarioNetoAnual))
        Dato("Neto por paga", "€ %.2f".format(r.salarioNetoPorPaga))

        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onVolver, modifier = Modifier.align(Alignment.End)) {
            Text("Volver")
        }
    }
}

/*COMPONENTE REUTILIZABLE PARA LA PANTALLA DE RESULTADOS*/
@Composable
private fun Dato(titulo: String, valor: String) {
    Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(titulo)
            Text(valor, fontSize = 18.sp)
        }
    }
}
