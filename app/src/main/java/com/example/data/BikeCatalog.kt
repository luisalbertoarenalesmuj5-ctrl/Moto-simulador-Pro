package com.example.data

data class BikeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: BikeCategory,
    val priceQuetzales: Long,
    val engineCc: Int,
    val horsepower: Int,
    val weightKg: Int,
    val topSpeedKmh: Float,
    val accelPower: Float,
    val brakingPower: Float,
    val handlingLean: Float,
    val suspensionTravel: Float,
    val offroadGripBonus: Float,
    val maxRpm: Float,
    val defaultPaintHex: String,
    val defaultWheelHex: String,
    val soundPitchHz: Float, // Base exhaust firing note
    val cylinderCount: Int
)

data class RiderOutfit(
    val id: String,
    val name: String,
    val jacketHex: String,
    val helmetHex: String,
    val pantsHex: String,
    val description: String
)

data class PaintSwatch(val name: String, val hex: String)

object BikeCatalog {
    val bikes: List<BikeSpec> = listOf(
        BikeSpec(
            id = "calle_quetzal_400",
            name = "Quetzal N400",
            subtitle = "Naked ágil para calles urbanas y curvas",
            category = BikeCategory.STREET,
            priceQuetzales = 0L,
            engineCc = 399, horsepower = 48, weightKg = 168,
            topSpeedKmh = 188f, accelPower = 1.0f, brakingPower = 1.0f,
            handlingLean = 1.08f, suspensionTravel = 0.14f, offroadGripBonus = 0.04f,
            maxRpm = 11500f, defaultPaintHex = "#1CD9C8", defaultWheelHex = "#243138",
            soundPitchHz = 78f, cylinderCount = 2
        ),
        BikeSpec(
            id = "cross_fuego_250",
            name = "Fuego MX250",
            subtitle = "Suspensión larga para terracería y volcanes",
            category = BikeCategory.CROSS,
            priceQuetzales = 0L,
            engineCc = 249, horsepower = 42, weightKg = 108,
            topSpeedKmh = 148f, accelPower = 1.18f, brakingPower = 0.94f,
            handlingLean = 1.24f, suspensionTravel = 0.28f, offroadGripBonus = 0.28f,
            maxRpm = 12800f, defaultPaintHex = "#FF7A2F", defaultWheelHex = "#1C2429",
            soundPitchHz = 56f, cylinderCount = 1
        ),
        BikeSpec(
            id = "enduro_peten_650",
            name = "Petén Rally 650",
            subtitle = "Adventure lista para selva, lluvia y largas rutas",
            category = BikeCategory.ENDURO,
            priceQuetzales = 6500L,
            engineCc = 689, horsepower = 74, weightKg = 204,
            topSpeedKmh = 212f, accelPower = 1.12f, brakingPower = 1.06f,
            handlingLean = 1.0f, suspensionTravel = 0.24f, offroadGripBonus = 0.24f,
            maxRpm = 10200f, defaultPaintHex = "#34D399", defaultWheelHex = "#D4A33A",
            soundPitchHz = 68f, cylinderCount = 2
        ),
        BikeSpec(
            id = "touring_atitlan_1200",
            name = "Atitlán GT 1200",
            subtitle = "Confort total entre los 22 departamentos",
            category = BikeCategory.TOURING,
            priceQuetzales = 9200L,
            engineCc = 1254, horsepower = 136, weightKg = 246,
            topSpeedKmh = 238f, accelPower = 1.08f, brakingPower = 1.14f,
            handlingLean = 0.88f, suspensionTravel = 0.18f, offroadGripBonus = 0.08f,
            maxRpm = 9000f, defaultPaintHex = "#38BDF8", defaultWheelHex = "#C2CFD8",
            soundPitchHz = 62f, cylinderCount = 2
        ),
        BikeSpec(
            id = "deportiva_volcan_600",
            name = "Volcán R600",
            subtitle = "Superdeportiva para la RN-14 y autopistas",
            category = BikeCategory.SPORT,
            priceQuetzales = 14800L,
            engineCc = 599, horsepower = 122, weightKg = 190,
            topSpeedKmh = 268f, accelPower = 1.32f, brakingPower = 1.24f,
            handlingLean = 1.18f, suspensionTravel = 0.11f, offroadGripBonus = -0.08f,
            maxRpm = 15200f, defaultPaintHex = "#EF4444", defaultWheelHex = "#E5B94C",
            soundPitchHz = 105f, cylinderCount = 4
        ),
        BikeSpec(
            id = "carreras_jade_rr",
            name = "Jade GP 1000RR",
            subtitle = "Prototipo de pista con aerodinámica extrema",
            category = BikeCategory.RACE,
            priceQuetzales = 24000L,
            engineCc = 999, horsepower = 212, weightKg = 176,
            topSpeedKmh = 318f, accelPower = 1.56f, brakingPower = 1.38f,
            handlingLean = 1.26f, suspensionTravel = 0.09f, offroadGripBonus = -0.14f,
            maxRpm = 16500f, defaultPaintHex = "#F8FAFC", defaultWheelHex = "#FF7A2F",
            soundPitchHz = 124f, cylinderCount = 4
        )
    )

    val outfits: List<RiderOutfit> = listOf(
        RiderOutfit("cuero_pro", "Cuero Pro", "#1C2933", "#1CD9C8", "#0E161C", "Traje deportivo con protecciones y casco quetzal"),
        RiderOutfit("enduro_rally", "Enduro Rally", "#C2591D", "#F4EFE6", "#3E4A42", "Chaqueta touring impermeable para selva y montaña"),
        RiderOutfit("urbano_gt", "Urbano Calle", "#2C3E50", "#FFB240", "#1E293B", "Estilo ciudadano ligero con visor ahumado"),
        RiderOutfit("maya_jade", "Edición Jade", "#0F766E", "#0B151B", "#162834", "Diseño ceremonial verde jade con franjas doradas")
    )

    val paintSwatches: List<PaintSwatch> = listOf(
        PaintSwatch("Quetzal", "#1CD9C8"),
        PaintSwatch("Lava", "#FF7A2F"),
        PaintSwatch("Carmesí", "#EF4444"),
        PaintSwatch("Jade", "#34D399"),
        PaintSwatch("Atitlán", "#38BDF8"),
        PaintSwatch("Obsidiana", "#243038"),
        PaintSwatch("Blanco Puro", "#F1F5F9"),
        PaintSwatch("Oro Maya", "#EAB308")
    )

    val wheelSwatches: List<PaintSwatch> = listOf(
        PaintSwatch("Plata", "#D1DCE3"),
        PaintSwatch("Grafito", "#222E36"),
        PaintSwatch("Oro", "#E5B94C"),
        PaintSwatch("Cyan", "#1CD9C8"),
        PaintSwatch("Lava", "#FF7A2F")
    )

    fun bikeById(id: String): BikeSpec = bikes.firstOrNull { it.id == id } ?: bikes.first()
    fun outfitById(id: String): RiderOutfit = outfits.firstOrNull { it.id == id } ?: outfits.first()
}
