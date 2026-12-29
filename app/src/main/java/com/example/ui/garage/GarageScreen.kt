package com.example.ui.garage

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BikeCatalog
import com.example.data.ExhaustStyle
import com.example.data.UserBikeState
import com.example.data.UserProfile
import com.example.engine.GuatemalaGlRenderer
import com.example.engine.GuatemalaGlSurface
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.LavaAmber
import com.example.ui.theme.MayaJade
import com.example.ui.theme.MistBorder
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.QuetzalCyan
import com.example.ui.theme.SlateCard

@Composable
fun GarageScreen(
    profile: UserProfile,
    bikes: List<UserBikeState>,
    onBuyOrSelectBike: (String) -> Unit,
    onPaintChanged: (String, String) -> Unit,
    onWheelChanged: (String, String) -> Unit,
    onExhaustChanged: (String, ExhaustStyle) -> Unit,
    onUpgradePart: (String, String) -> Unit,
    onRepairRefuel: (String) -> Unit,
    onSelectOutfit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewBikeId by remember(profile.selectedBikeId) { mutableStateOf(profile.selectedBikeId) }
    val previewSpec = BikeCatalog.bikeById(previewBikeId)
    val owned = previewBikeId in profile.ownedBikeIds
    val bikeState = bikes.firstOrNull { it.bikeId == previewBikeId } ?: UserBikeState(
        bikeId = previewBikeId,
        paintHex = previewSpec.defaultPaintHex,
        wheelHex = previewSpec.defaultWheelHex
    )

    val garageRenderer = remember { GuatemalaGlRenderer(garageMode = true) }
    LaunchedEffect(previewSpec, bikeState, profile.selectedOutfitId) {
        garageRenderer.activeBike = previewSpec
        garageRenderer.activeBikeState = bikeState
        garageRenderer.activeOutfitId = profile.selectedOutfitId
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + 3D Interactive Showroom
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .background(ObsidianNight)
            ) {
                AsyncImage(
                    model = R.drawable.img_garage_studio_1798507836875,
                    contentDescription = "Estudio de garaje Guatemala",
                    contentScale = ContentScale.Crop,
                    alpha = 0.22f,
                    modifier = Modifier.fillMaxSize()
                )
                GuatemalaGlSurface(
                    renderer = garageRenderer,
                    enableGarageOrbitDrag = true,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("GARAJE 3D", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text("Arrastra para girar la motocicleta", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianNight.copy(alpha = 0.85f),
                        modifier = Modifier.border(1.dp, MistBorder, RoundedCornerShape(50))
                    ) {
                        Text(
                            "Q${"%,d".format(profile.quetzales)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = LavaAmber,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bike badge bottom overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(previewSpec.category.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
                    Text(previewSpec.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("${previewSpec.engineCc} cc · ${previewSpec.horsepower} HP · ${previewSpec.weightKg} kg", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Bike Catalog Row (all 6 classes)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(BikeCatalog.bikes) { spec ->
                    val isOwned = spec.id in profile.ownedBikeIds
                    val isPreview = spec.id == previewBikeId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPreview) SlateCard else BasaltSurface,
                        modifier = Modifier
                            .width(150.dp)
                            .border(
                                if (isPreview) 1.5.dp else 1.dp,
                                if (isPreview) QuetzalCyan else MistBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { previewBikeId = spec.id }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(spec.category.label, style = MaterialTheme.typography.labelSmall, color = LavaAmber)
                                Icon(
                                    imageVector = if (isOwned) Icons.Filled.Check else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isOwned) MayaJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(spec.name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (isOwned) {
                                    if (profile.selectedBikeId == spec.id) "Equipada" else "En tu garaje"
                                } else "Q${"%,d".format(spec.priceQuetzales)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOwned) QuetzalCyan else LavaAmber
                            )
                        }
                    }
                }
            }
        }

        // Action CTA: Equip / Buy + Repair
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onBuyOrSelectBike(previewBikeId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) QuetzalCyan else LavaAmber,
                        contentColor = Color(0xFF031F1D)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("garage_select_buy_button")
                ) {
                    Text(
                        when {
                            !owned -> "Comprar Q${"%,d".format(previewSpec.priceQuetzales)}"
                            profile.selectedBikeId == previewBikeId -> "Moto Equipada"
                            else -> "Equipar ${previewSpec.name}"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (owned) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        modifier = Modifier
                            .height(50.dp)
                            .border(1.dp, MistBorder, RoundedCornerShape(12.dp))
                            .clickable { onRepairRefuel(previewBikeId) }
                            .testTag("garage_repair_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = MayaJade, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Q250", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        // Stats Bars
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, MistBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBar("Velocidad máx.", "${previewSpec.topSpeedKmh.toInt()} km/h", (previewSpec.topSpeedKmh / 330f).coerceIn(0f, 1f), QuetzalCyan)
                    StatBar("Aceleración", "${(previewSpec.accelPower * 60).toInt()}%", (previewSpec.accelPower / 1.65f).coerceIn(0f, 1f), LavaAmber)
                    StatBar("Estado / Gasolina", "${bikeState.conditionPct}% / ${bikeState.fuelPct}%", (bikeState.conditionPct / 100f).coerceIn(0f, 1f), MayaJade)
                }
            }
        }

        if (owned) {
            // Paint & Rim Customizer
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("COLOR DE CARROCERÍA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BikeCatalog.paintSwatches) { sw ->
                            ColorDot(
                                hex = sw.hex,
                                selected = bikeState.paintHex.equals(sw.hex, ignoreCase = true),
                                onClick = { onPaintChanged(previewBikeId, sw.hex) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("COLOR DE RINES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BikeCatalog.wheelSwatches) { sw ->
                            ColorDot(
                                hex = sw.hex,
                                selected = bikeState.wheelHex.equals(sw.hex, ignoreCase = true),
                                onClick = { onWheelChanged(previewBikeId, sw.hex) }
                            )
                        }
                    }
                }
            }

            // Exhaust Upgrades
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("ESCAPE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ExhaustStyle.entries.forEach { st ->
                            val active = bikeState.exhaustStyle == st.name
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) QuetzalCyan.copy(alpha = 0.2f) else SlateCard,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .border(1.dp, if (active) QuetzalCyan else MistBorder, RoundedCornerShape(12.dp))
                                    .clickable { onExhaustChanged(previewBikeId, st) }
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    Text(st.label, style = MaterialTheme.typography.labelLarge, color = if (active) QuetzalCyan else Color.White, maxLines = 1)
                                    Text(if (st.cost == 0) "Incluido" else "Q${st.cost}", style = MaterialTheme.typography.labelSmall, color = LavaAmber)
                                }
                            }
                        }
                    }
                }
            }

            // Performance Upgrades
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MEJORAS MECÁNICAS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    UpgradeRow("Motor", bikeState.engineLvl) { onUpgradePart(previewBikeId, "engine") }
                    UpgradeRow("Frenos ABS", bikeState.brakesLvl) { onUpgradePart(previewBikeId, "brakes") }
                    UpgradeRow("Suspensión", bikeState.suspensionLvl) { onUpgradePart(previewBikeId, "suspension") }
                    UpgradeRow("Neumáticos", bikeState.tiresLvl) { onUpgradePart(previewBikeId, "tires") }
                }
            }
        }

        // Rider Outfit Selector
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("VESTIMENTA DEL CONDUCTOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BikeCatalog.outfits) { outfit ->
                        val active = profile.selectedOutfitId == outfit.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) SlateCard else BasaltSurface,
                            modifier = Modifier
                                .width(156.dp)
                                .border(if (active) 1.5.dp else 1.dp, if (active) LavaAmber else MistBorder, RoundedCornerShape(14.dp))
                                .clickable { onSelectOutfit(outfit.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(AndroidColor.parseColor(outfit.helmetHex))))
                                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(AndroidColor.parseColor(outfit.jacketHex))))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(outfit.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(outfit.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: String, progress: Float, tint: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = tint)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = tint,
            trackColor = ObsidianNight,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun ColorDot(hex: String, selected: Boolean, onClick: () -> Unit) {
    val col = try { Color(AndroidColor.parseColor(hex)) } catch (_: Throwable) { QuetzalCyan }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else MistBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(col)
        )
    }
}

@Composable
private fun UpgradeRow(label: String, level: Long, onUpgrade: () -> Unit) {
    val isMax = level >= 5L
    val cost = level * 900L
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MistBorder, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Nivel $level / 5", style = MaterialTheme.typography.labelSmall, color = QuetzalCyan)
            }
            Button(
                onClick = onUpgrade,
                enabled = !isMax,
                colors = ButtonDefaults.buttonColors(containerColor = LavaAmber, contentColor = Color(0xFF2A1002)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(if (isMax) Icons.Filled.Speed else Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isMax) "MÁX" else "Q$cost", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
