package com.ucaldas.perfil

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/*
 * ─────────────────────────────────────────────────────────────────────
 *  INTERRUPTORES PARA TOMAR LAS CAPTURAS DE "ANTES" (ver PRUEBAS.md)
 *  - En false (valor de entrega) la app funciona correctamente.
 *  - Pon uno en true, ejecuta, toma la captura del bug y devuélvelo a false.
 * ─────────────────────────────────────────────────────────────────────
 */

/** Parte 2: true = la lista de logros usa mutableListOf (no se actualiza). */
const val DEMO_BUG_LISTA = false

/** Parte 3: true = el contador usa remember (se pierde al rotar). */
const val DEMO_BUG_ROTACION = false

private const val TAG = "Taller4"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // Surface aplica el color de fondo del tema a toda la pantalla
                Surface(modifier = Modifier.fillMaxSize()) {
                    PerfilScreen()
                }
            }
        }
    }
}

@Composable
fun PerfilScreen() {
    // ── Estado de la pantalla ────────────────────────────────────────
    // rememberSaveable guarda el valor en el Bundle de la Activity, así
    // sobrevive a la destrucción/recreación que ocurre al rotar.
    var nombre by rememberSaveable { mutableStateOf("Ana Gómez") }
    var editando by rememberSaveable { mutableStateOf(false) }
    var borrador by rememberSaveable { mutableStateOf("") }

    // Parte 3: contador. Con DEMO_BUG_ROTACION = true se reproduce el bug.
    // (La condición es una constante, así que siempre se ejecuta la misma rama
    // y el orden de llamadas a remember no cambia entre recomposiciones.)
    var publicaciones by (
        if (DEMO_BUG_ROTACION) remember { mutableStateOf(0) }
        else rememberSaveable { mutableStateOf(0) }
    )

    // Parte 2: lista de logros.
    // mutableStateListOf devuelve una SnapshotStateList: cada add() se registra
    // en el sistema de snapshots y Compose recompone a quien la lee.
    // Limitación conocida: no se puede usar con rememberSaveable sin un Saver,
    // así que la lista se pierde al rotar (se resolverá con ViewModel en la Clase 08).
    val logros: MutableList<String> =
        if (DEMO_BUG_LISTA) remember { mutableListOf("Primer commit") }
        else remember { mutableStateListOf("Primer commit") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // verticalScroll permite ver todo el contenido en horizontal (al rotar
            // la pantalla queda baja y el formulario no cabría)
            .verticalScroll(rememberScrollState())
            // padding DESPUÉS de fillMaxSize: el área ocupa toda la pantalla y el
            // contenido queda separado 16dp de los bordes
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Bonus C: las iniciales se calculan a partir del nombre actual
        Avatar(iniciales = inicialesDe(nombre))

        Spacer(modifier = Modifier.height(12.dp))

        // Parte 6 (validación): si el nombre está vacío se muestra un texto por defecto
        Text(
            text = nombre.ifBlank { "Usuario sin nombre" },
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Ingeniería de Sistemas",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        TarjetaPublicaciones(
            publicaciones = publicaciones,
            onSumar = { publicaciones++ },
            onRestar = { if (publicaciones > 0) publicaciones-- }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Botón que abre/cierra el formulario de edición
        Button(onClick = {
            borrador = nombre
            editando = !editando
        }) {
            Text(if (editando) "Cancelar" else "Editar perfil")
        }

        // Bonus A: el formulario aparece/desaparece con animación
        AnimatedVisibility(visible = editando) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                OutlinedTextField(
                    value = borrador,
                    // Sin esta línea el TextField no acepta escritura:
                    // el texto mostrado SIEMPRE es el estado `borrador`.
                    onValueChange = { borrador = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        nombre = borrador.ifBlank { "Usuario sin nombre" }
                        editando = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar") }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        SeccionLogros(logros = logros)
    }
}

/** Avatar circular con las iniciales superpuestas (Box apila sus hijos). */
@Composable
fun Avatar(iniciales: String) {
    Box(
        modifier = Modifier
            // ORDEN OBLIGATORIO: size → clip → background.
            // 1) size fija el área de 96dp.
            // 2) clip recorta todo lo que se dibuje DESPUÉS con forma de círculo.
            // 3) background pinta dentro del recorte → fondo circular.
            // Si background fuera antes de clip, se pintaría un cuadrado sin recortar.
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = iniciales,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
fun TarjetaPublicaciones(
    publicaciones: Int,
    onSumar: () -> Unit,
    onRestar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // El padding va en el contenido INTERNO de la Card: el color de la
                // tarjeta llega hasta el borde y solo el contenido se separa.
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Publicaciones", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$publicaciones",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Bonus B: deshabilitado cuando el contador está en 0
                Button(onClick = onRestar, enabled = publicaciones > 0) { Text("-") }
                Spacer(modifier = Modifier.width(16.dp))
                Button(onClick = onSumar) { Text("+") }
            }
        }
    }
}

@Composable
fun SeccionLogros(logros: MutableList<String>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text("Logros", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        logros.forEach { logro ->
            Text(text = "• $logro", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = {
            logros.add("Nuevo logro ${logros.size + 1}")
            // Evidencia de la Parte 2: en Logcat (filtro "Taller4") el tamaño sube
            // aunque, con DEMO_BUG_LISTA = true, la pantalla no cambie.
            Log.d(TAG, "Tamaño de la lista: ${logros.size}")
        }) {
            Text("Agregar logro")
        }
    }
}

/** Bonus C: "Carlos Pérez" → "CP"; texto vacío → "?" */
private fun inicialesDe(nombre: String): String =
    nombre.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

@Preview(showBackground = true, name = "Perfil")
@Composable
fun PerfilScreenPreview() {
    MaterialTheme { PerfilScreen() }
}
