package com.example.ui.resources

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.LicenseStatus
import com.example.data.LodQuality
import com.example.data.ResourceAuditData
import com.example.data.UserProfile
import com.example.data.safeLodQuality
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.FuegoCrimson
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard

@Composable
fun ResourcesScreen(
    profile: UserProfile,
    onLodChanged: (LodQuality) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLod = safeLodQuality(profile.lodQuality)
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text("RECURSOS, LICENCIAS Y LOD", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    Text("Auditoría honesta de fuentes 3D y optimización Android", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Android Performance / LOD Optimizer
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, QuetzalCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = QuetzalCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("OPTIMIZACIÓN ANDROID / LOD POR ZONAS", style = MaterialTheme.typography.labelLarge, color = QuetzalCyan)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Controla la distancia de dibujado y densidad de mallas 3D para mantener FPS estables en tu dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LodQuality.entries.forEach { lod ->
                            val selected = lod == activeLod
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) QuetzalCyan.copy(alpha = 0.22f) else BasaltSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .border(1.dp, if (selected) QuetzalCyan else MistBorder, RoundedCornerShape(12.dp))
                                    .clickable { onLodChanged(lod) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(lod.label, style = MaterialTheme.typography.labelLarge, color = if (selected) QuetzalCyan else Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("AUDITORÍA DE ENLACES Y LICENCIAS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        items(ResourceAuditData.items, key = { it.id }) { item ->
            val isVerifiedOpen = item.licenseStatus != LicenseStatus.VERIFY_PAGE
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MistBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (isVerifiedOpen) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isVerifiedOpen) MayaJade else LavaAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(item.licenseStatus.label, style = MaterialTheme.typography.labelMedium, color = if (isVerifiedOpen) MayaJade else LavaAmber)
                    Text("Formatos: ${item.formatInfo}", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
                    Text(item.licenseSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.integrationNote, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
            }
        }

        // Account Sign-Out
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BasaltSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MistBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cuenta activa: ${profile.displayName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = FuegoCrimson.copy(alpha = 0.2f), contentColor = FuegoCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar sesión")
                    }
                }
            }
        }
    }
}
