package com.example.radiopatio.comunidad.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiopatio.comunidad.model.Comunidad

@Composable
fun DialogoSolicitarAdmin(
    comunidad: Comunidad,
    procesando: Boolean,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        title = {
            Text(
                text = "Solicitar administración",
                fontWeight = FontWeight.Bold,
                color = ComunidadColores.AzulPrincipal
            )
        },
        text = {
            Text(
                text = "${comunidad.nombre} ya tiene un administrador de fincas asignado. " +
                    "Se enviará una solicitud de traspaso y permanecerás fuera de esta comunidad hasta que la acepte.",
                fontSize = 13.sp,
                color = Color(0xFF455A64)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(containerColor = ComunidadColores.VerdeOscuro)
            ) {
                Text("Enviar solicitud")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        }
    )
}

@Composable
fun DialogoSolicitarIngresoVecino(
    comunidad: Comunidad,
    viviendaSolicitada: String,
    procesando: Boolean,
    onViviendaChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!procesando) onDismiss() },
        containerColor = Color.White,
        title = {
            Text(
                text = "Solicitar acceso",
                fontWeight = FontWeight.Bold,
                color = ComunidadColores.AzulPrincipal
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Para unirte a \"${comunidad.nombre}\", su administrador de fincas debe verificar que eres miembro. Tu unión no será efectiva hasta que apruebe tu solicitud.",
                    fontSize = 13.sp,
                    color = Color(0xFF455A64)
                )
                OutlinedTextField(
                    value = viviendaSolicitada,
                    onValueChange = onViviendaChange,
                    label = { Text("Tu vivienda / piso *") },
                    placeholder = {
                        Text(
                            if (comunidad.esEdificio) "Ej: 3º B" else "Ej: Casa 12"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                enabled = !procesando && viviendaSolicitada.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ComunidadColores.VerdeOscuro)
            ) {
                Text("Enviar solicitud")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        }
    )
}
