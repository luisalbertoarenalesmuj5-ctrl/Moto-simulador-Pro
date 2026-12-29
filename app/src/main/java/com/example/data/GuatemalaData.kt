package com.example.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class GuatemalaBiome(val label: String) {
    METROPOLIS("Ciudad y Valle"),
    COLONIAL_VOLCANO("Colonial y Volcanes"),
    LAKE_HIGHLANDS("Lago y Altiplano"),
    HIGHLANDS("Altiplano Occidental"),
    PACIFIC_COAST("Costa del Pacífico"),
    CARIBBEAN("Caribe y Bahía"),
    CLOUD_FOREST("Bosque Nuboso"),
    MAYA_JUNGLE("Selva Tropical y Maya"),
    DRY_VALLEY("Valle Oriental")
}

data class VolcanoLandmark(
    val id: String,
    val name: String,
    val altitudeM: Int,
    val activeLava: Boolean,
    val offsetX: Float,
    val offsetZ: Float,
    val radius: Float,
    val height: Float
)

data class Department(
    val id: String,
    val name: String,
    val capital: String,
    val keyTowns: List<String>,
    val highwayCode: String,
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Int,
    val biome: GuatemalaBiome,
    val surface: RoadSurface,
    val landmarkName: String,
    val description: String,
    val hasLake: Boolean = false,
    val hasMayaTemple: Boolean = false,
    val hasBeach: Boolean = false,
    val hasColonialArch: Boolean = false,
    val hasCitySkyline: Boolean = false,
    val volcanoes: List<VolcanoLandmark> = emptyList(),
    val recommendedWeather: WeatherType = WeatherType.CLEAR
)

data class MissionDef(
    val id: String,
    val title: String,
    val description: String,
    val mode: GameMode,
    val startDeptId: String,
    val targetDeptId: String,
    val rewardQuetzales: Long,
    val rewardXp: Long,
    val checkpointCount: Int,
    val checkpointSpacingM: Float,
    val targetSpeedKmh: Float = 0f
)

data class HighwayLink(
    val fromId: String,
    val toId: String,
    val code: String,
    val label: String
)

object GuatemalaData {

    val departments: List<Department> = listOf(
        Department(
            id = "guatemala",
            name = "Guatemala",
            capital = "Ciudad de Guatemala",
            keyTowns = listOf("Mixco", "Villa Nueva", "Fraijanes", "San José Pinula"),
            highwayCode = "CA-1 / CA-9",
            latitude = 14.6349, longitude = -90.5069, altitudeM = 1500,
            biome = GuatemalaBiome.METROPOLIS,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Torre del Reformador y Avenida Reforma",
            description = "Capital metropolitana rodeada de barrancos, puentes urbanos y el Volcán Pacaya al sur.",
            hasCitySkyline = true,
            volcanoes = listOf(
                VolcanoLandmark("pacaya_gt", "Volcán Pacaya", 2552, true, 120f, -210f, 105f, 78f),
                VolcanoLandmark("agua_gt", "Volcán de Agua", 3760, false, -145f, -240f, 125f, 108f)
            )
        ),
        Department(
            id = "sacatepequez",
            name = "Sacatepéquez",
            capital = "Antigua Guatemala",
            keyTowns = listOf("Ciudad Vieja", "San Juan del Obispo", "Sumpango", "Santa Lucía Milpas Altas"),
            highwayCode = "RN-14 / RN-10",
            latitude = 14.5586, longitude = -90.7295, altitudeM = 1530,
            biome = GuatemalaBiome.COLONIAL_VOLCANO,
            surface = RoadSurface.COBBLESTONE,
            landmarkName = "Arco de Santa Catalina y Volcán de Fuego",
            description = "Calles empedradas coloniales vigiladas por los volcanes de Agua, Fuego y Acatenango.",
            hasColonialArch = true,
            volcanoes = listOf(
                VolcanoLandmark("fuego", "Volcán de Fuego", 3763, true, -115f, -210f, 118f, 125f),
                VolcanoLandmark("acatenango", "Volcán Acatenango", 3976, false, -205f, -195f, 130f, 135f),
                VolcanoLandmark("agua", "Volcán de Agua", 3760, false, 125f, -175f, 112f, 115f)
            ),
            recommendedWeather = WeatherType.CLEAR
        ),
        Department(
            id = "escuintla",
            name = "Escuintla",
            capital = "Escuintla",
            keyTowns = listOf("Santa Lucía Cotzumalguapa", "Puerto San José", "Palín", "Siquinalá"),
            highwayCode = "CA-2 / Autopista Palín-Escuintla",
            latitude = 14.3050, longitude = -90.7850, altitudeM = 347,
            biome = GuatemalaBiome.PACIFIC_COAST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Autopista hacia el Pacífico y Fincas de Caña",
            description = "Descenso veloz desde los volcanes hasta la planicie tropical y playas volcánicas.",
            hasBeach = true,
            volcanoes = listOf(
                VolcanoLandmark("pacaya_esc", "Volcán Pacaya", 2552, true, 120f, -195f, 110f, 92f),
                VolcanoLandmark("fuego_esc", "Volcán de Fuego", 3763, true, -120f, -230f, 125f, 122f)
            )
        ),
        Department(
            id = "solola",
            name = "Sololá",
            capital = "Sololá",
            keyTowns = listOf("Panajachel", "Santiago Atitlán", "San Pedro La Laguna", "San Juan La Laguna"),
            highwayCode = "CA-1 / RN-01",
            latitude = 14.7408, longitude = -91.1569, altitudeM = 1562,
            biome = GuatemalaBiome.LAKE_HIGHLANDS,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Mirador Lago de Atitlán · Panajachel",
            description = "Curvas de montaña sobre el lago volcánico más emblemático de Guatemala.",
            hasLake = true,
            volcanoes = listOf(
                VolcanoLandmark("san_pedro", "Volcán San Pedro", 3020, false, -130f, -200f, 98f, 96f),
                VolcanoLandmark("toliman", "Volcán Tolimán", 3158, false, 95f, -210f, 108f, 102f),
                VolcanoLandmark("atitlan", "Volcán Atitlán", 3537, false, 155f, -245f, 120f, 116f)
            ),
            recommendedWeather = WeatherType.FOG
        ),
        Department(
            id = "peten",
            name = "Petén",
            capital = "Flores",
            keyTowns = listOf("Tikal", "Santa Elena", "Sayaxché", "Poptún"),
            highwayCode = "CA-13",
            latitude = 16.9296, longitude = -89.8927, altitudeM = 127,
            biome = GuatemalaBiome.MAYA_JUNGLE,
            surface = RoadSurface.JUNGLE_DIRT,
            landmarkName = "Parque Nacional Tikal · Gran Jaguar",
            description = "Selva tropical profunda, laguna Petén Itzá y templos mayas emergiendo entre la neblina.",
            hasLake = true,
            hasMayaTemple = true
        ),
        Department(
            id = "quetzaltenango",
            name = "Quetzaltenango",
            capital = "Quetzaltenango (Xela)",
            keyTowns = listOf("Almolonga", "Zunil", "Coatepeque", "Salcajá"),
            highwayCode = "RN-09 / CA-1",
            latitude = 14.8347, longitude = -91.5181, altitudeM = 2333,
            biome = GuatemalaBiome.HIGHLANDS,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Cerro El Baúl y Volcán Santa María",
            description = "Altiplano frío, valles agrícolas y el imponente macizo volcánico Santa María y Santiaguito.",
            hasColonialArch = true,
            volcanoes = listOf(
                VolcanoLandmark("santa_maria", "Volcán Santa María", 3772, true, -110f, -210f, 125f, 125f)
            ),
            recommendedWeather = WeatherType.FOG
        ),
        Department(
            id = "retalhuleu",
            name = "Retalhuleu",
            capital = "Retalhuleu",
            keyTowns = listOf("Champerico", "San Martín Zapotitlán", "El Asintal"),
            highwayCode = "CA-2",
            latitude = 14.5361, longitude = -91.6778, altitudeM = 239,
            biome = GuatemalaBiome.PACIFIC_COAST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Ruta al Pacífico y Champerico",
            description = "Tramo cálido de palmeras, puentes sobre ríos costeros y rectas veloces.",
            hasBeach = true
        ),
        Department(
            id = "suchitepequez",
            name = "Suchitepéquez",
            capital = "Mazatenango",
            keyTowns = listOf("Cuyotenango", "San Antonio Suchitepéquez", "Patulul"),
            highwayCode = "CA-2",
            latitude = 14.5342, longitude = -91.5033, altitudeM = 371,
            biome = GuatemalaBiome.PACIFIC_COAST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Corredor de Mazatenango",
            description = "Zona agrícola de cacao, hule y fincas tropicales bajo el pie de monte volcánico.",
            volcanoes = listOf(
                VolcanoLandmark("atitlan_su", "Volcán Atitlán", 3537, false, 130f, -230f, 118f, 108f)
            )
        ),
        Department(
            id = "izabal",
            name = "Izabal",
            capital = "Puerto Barrios",
            keyTowns = listOf("Lívingston", "Río Dulce", "El Estor", "Morales"),
            highwayCode = "CA-9 / CA-13",
            latitude = 15.7278, longitude = -88.5944, altitudeM = 10,
            biome = GuatemalaBiome.CARIBBEAN,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Puente de Río Dulce y Puerto Barrios",
            description = "Brisa del Caribe, muelles tropicales y vegetación exuberante junto al Lago de Izabal.",
            hasLake = true,
            hasBeach = true,
            recommendedWeather = WeatherType.RAIN
        ),
        Department(
            id = "alta_verapaz",
            name = "Alta Verapaz",
            capital = "Cobán",
            keyTowns = listOf("Lanquín", "San Pedro Carchá", "Tactic", "Chisec"),
            highwayCode = "CA-14",
            latitude = 15.4694, longitude = -90.3711, altitudeM = 1317,
            biome = GuatemalaBiome.CLOUD_FOREST,
            surface = RoadSurface.VOLCANIC_GRAVEL,
            landmarkName = "Ruta Bosque Nuboso · Cobán y Semuc",
            description = "Sierra verde, lluvia chipi-chipi, cafetales de altura y caminos técnicos para enduro.",
            recommendedWeather = WeatherType.RAIN
        ),
        Department(
            id = "quiche",
            name = "Quiché",
            capital = "Santa Cruz del Quiché",
            keyTowns = listOf("Chichicastenango", "Nebaj", "Joyabaj", "Uspantán"),
            highwayCode = "RN-15",
            latitude = 14.9436, longitude = -91.1114, altitudeM = 1965,
            biome = GuatemalaBiome.HIGHLANDS,
            surface = RoadSurface.COBBLESTONE,
            landmarkName = "Plaza de Chichicastenango",
            description = "Caminos sinuosos de pinos, neblina matinal y vibrantes mercados tradicionales.",
            hasColonialArch = true
        ),
        Department(
            id = "huehuetenango",
            name = "Huehuetenango",
            capital = "Huehuetenango",
            keyTowns = listOf("Todos Santos Cuchumatán", "Chiantla", "Jacaltenango"),
            highwayCode = "CA-1 / RN-09N",
            latitude = 15.3197, longitude = -91.4714, altitudeM = 1901,
            biome = GuatemalaBiome.HIGHLANDS,
            surface = RoadSurface.VOLCANIC_GRAVEL,
            landmarkName = "Mirador Sierra de los Cuchumatanes",
            description = "La cordillera más alta de Centroamérica, con curvas cerradas y vistas dramáticas.",
            volcanoes = listOf(
                VolcanoLandmark("cuchumatan", "Sierra Cuchumatanes", 3837, false, -110f, -210f, 150f, 118f)
            )
        ),
        Department(
            id = "jutiapa",
            name = "Jutiapa",
            capital = "Jutiapa",
            keyTowns = listOf("Asunción Mita", "Moyuta", "Jalpatagua"),
            highwayCode = "CA-1 Oriente",
            latitude = 14.2917, longitude = -89.8958, altitudeM = 895,
            biome = GuatemalaBiome.DRY_VALLEY,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Corredor Oriental y Volcán Chingo",
            description = "Carreteras cálidas de oriente entre colinas secas, puentes y tramos de alta velocidad.",
            volcanoes = listOf(
                VolcanoLandmark("chingo", "Volcán Chingo", 1775, false, 130f, -200f, 95f, 70f)
            )
        ),
        Department(
            id = "chiquimula",
            name = "Chiquimula",
            capital = "Chiquimula",
            keyTowns = listOf("Esquipulas", "Ipala", "Jocotán", "Quezaltepeque"),
            highwayCode = "CA-10",
            latitude = 14.8000, longitude = -89.5458, altitudeM = 424,
            biome = GuatemalaBiome.DRY_VALLEY,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Ruta de Peregrinación a Esquipulas",
            description = "Ascensos montañosos entre valles soleados y curvas abiertas hacia la frontera.",
            hasColonialArch = true
        ),
        Department(
            id = "jalapa",
            name = "Jalapa",
            capital = "Jalapa",
            keyTowns = listOf("Mataquescuintla", "San Pedro Pinula", "Monjas"),
            highwayCode = "RN-19",
            latitude = 14.6347, longitude = -89.9889, altitudeM = 1362,
            biome = GuatemalaBiome.HIGHLANDS,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Volcán Jumay y Valle de Jalapa",
            description = "Clima templado de montaña ideal para conducción deportiva y touring.",
            volcanoes = listOf(
                VolcanoLandmark("jumay", "Volcán Jumay", 2176, false, -110f, -195f, 98f, 82f)
            )
        ),
        Department(
            id = "zacapa",
            name = "Zacapa",
            capital = "Zacapa",
            keyTowns = listOf("Estanzuela", "Gualán", "Río Hondo", "Teculután"),
            highwayCode = "CA-9 Norte",
            latitude = 14.9722, longitude = -89.5306, altitudeM = 220,
            biome = GuatemalaBiome.DRY_VALLEY,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Valle del Motagua",
            description = "Rectas cálidas bajo la imponente Sierra de las Minas para desafíos de velocidad."
        ),
        Department(
            id = "san_marcos",
            name = "San Marcos",
            capital = "San Marcos",
            keyTowns = listOf("San Pedro Sacatepéquez", "Malacatán", "Tajumulco"),
            highwayCode = "RN-12",
            latitude = 14.9639, longitude = -91.7944, altitudeM = 2398,
            biome = GuatemalaBiome.HIGHLANDS,
            surface = RoadSurface.VOLCANIC_GRAVEL,
            landmarkName = "Faldas del Volcán Tajumulco (4,220 m)",
            description = "Rutas de altura frente al punto más alto de toda Centroamérica.",
            volcanoes = listOf(
                VolcanoLandmark("tajumulco", "Volcán Tajumulco", 4220, false, -120f, -210f, 138f, 142f)
            ),
            recommendedWeather = WeatherType.FOG
        ),
        Department(
            id = "totonicapan",
            name = "Totonicapán",
            capital = "Totonicapán",
            keyTowns = listOf("Momostenango", "San Cristóbal Totonicapán", "Cuatro Caminos"),
            highwayCode = "CA-1 Occidente",
            latitude = 14.9117, longitude = -91.3611, altitudeM = 2495,
            biome = GuatemalaBiome.CLOUD_FOREST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Cumbre de Alaska y Cuatro Caminos",
            description = "Paso de montaña con bosques de pino, curvas fluidas y bruma helada.",
            recommendedWeather = WeatherType.FOG
        ),
        Department(
            id = "chimaltenango",
            name = "Chimaltenango",
            capital = "Chimaltenango",
            keyTowns = listOf("Tecpán", "Comalapa", "El Tejar", "Patzún"),
            highwayCode = "CA-1",
            latitude = 14.6611, longitude = -90.8194, altitudeM = 1800,
            biome = GuatemalaBiome.COLONIAL_VOLCANO,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Paso de Tecpán e Iximché",
            description = "Bosques altos de ciprés enlazando el valle central con el altiplano.",
            hasMayaTemple = true,
            volcanoes = listOf(
                VolcanoLandmark("acatenango_ch", "Volcán Acatenango", 3976, false, -125f, -220f, 128f, 126f)
            )
        ),
        Department(
            id = "baja_verapaz",
            name = "Baja Verapaz",
            capital = "Salamá",
            keyTowns = listOf("Rabinal", "Purulhá", "San Jerónimo"),
            highwayCode = "CA-14",
            latitude = 15.1028, longitude = -90.3181, altitudeM = 940,
            biome = GuatemalaBiome.CLOUD_FOREST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Corredor del Quetzal · Purulhá",
            description = "Laderas verdes cubiertas de niebla y carreteras escénicas hacia las Verapaces."
        ),
        Department(
            id = "el_progreso",
            name = "El Progreso",
            capital = "Guastatoya",
            keyTowns = listOf("Sanarate", "El Rancho", "Sansare", "Morazán"),
            highwayCode = "CA-9",
            latitude = 14.8542, longitude = -90.0686, altitudeM = 515,
            biome = GuatemalaBiome.DRY_VALLEY,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Cruce El Rancho · Ruta al Atlántico",
            description = "Tramo rápido de autopista que conecta la capital con Izabal y las Verapaces."
        ),
        Department(
            id = "santa_rosa",
            name = "Santa Rosa",
            capital = "Cuilapa",
            keyTowns = listOf("Barberena", "Chiquimulilla", "Monterrico", "Taxisco"),
            highwayCode = "CA-1 / CA-2",
            latitude = 14.2778, longitude = -90.2986, altitudeM = 893,
            biome = GuatemalaBiome.PACIFIC_COAST,
            surface = RoadSurface.ASPHALT,
            landmarkName = "Laguna El Pino y Playa Monterrico",
            description = "De bosques frescos de altura hasta la costa volcánica de arena negra.",
            hasLake = true,
            hasBeach = true
        )
    )

    val highways: List<HighwayLink> = listOf(
        HighwayLink("huehuetenango", "totonicapan", "CA-1", "Interamericana"),
        HighwayLink("san_marcos", "quetzaltenango", "RN-12", "Altiplano"),
        HighwayLink("quetzaltenango", "totonicapan", "RN-09", "Cuatro Caminos"),
        HighwayLink("totonicapan", "solola", "CA-1", "Ruta Atitlán"),
        HighwayLink("solola", "quiche", "RN-15", "Chichicastenango"),
        HighwayLink("solola", "chimaltenango", "CA-1", "Tecpán"),
        HighwayLink("chimaltenango", "sacatepequez", "RN-10", "Antigua"),
        HighwayLink("sacatepequez", "guatemala", "CA-1", "Cuesta Las Cañas"),
        HighwayLink("sacatepequez", "escuintla", "RN-14", "Ruta de los Volcanes"),
        HighwayLink("guatemala", "escuintla", "CA-9", "Palín-Escuintla"),
        HighwayLink("retalhuleu", "suchitepequez", "CA-2", "Pacífico"),
        HighwayLink("suchitepequez", "escuintla", "CA-2", "Santa Lucía"),
        HighwayLink("retalhuleu", "quetzaltenango", "RN-09", "El Zarco"),
        HighwayLink("escuintla", "santa_rosa", "CA-2", "Chiquimulilla"),
        HighwayLink("guatemala", "santa_rosa", "CA-1", "Barberena"),
        HighwayLink("santa_rosa", "jutiapa", "CA-1", "Oriente"),
        HighwayLink("guatemala", "jalapa", "RN-19", "Jalapa"),
        HighwayLink("jalapa", "jutiapa", "RN-19", "Monjas"),
        HighwayLink("guatemala", "el_progreso", "CA-9", "Atlántico"),
        HighwayLink("el_progreso", "baja_verapaz", "CA-14", "El Rancho"),
        HighwayLink("baja_verapaz", "alta_verapaz", "CA-14", "Verapaces"),
        HighwayLink("el_progreso", "zacapa", "CA-9", "Motagua"),
        HighwayLink("zacapa", "chiquimula", "CA-10", "Esquipulas"),
        HighwayLink("zacapa", "izabal", "CA-9", "Puerto Barrios"),
        HighwayLink("alta_verapaz", "peten", "CA-13", "Poptún-Flores"),
        HighwayLink("izabal", "peten", "CA-13", "Río Dulce-Petén")
    )

    val missions: List<MissionDef> = listOf(
        MissionDef(
            id = "m_rn14_fuego",
            title = "Ruta de los Volcanes · RN-14",
            description = "Recorre 5 puntos de control frente al Volcán de Fuego y Acatenango desde Antigua.",
            mode = GameMode.RACE,
            startDeptId = "sacatepequez",
            targetDeptId = "escuintla",
            rewardQuetzales = 2400L,
            rewardXp = 350L,
            checkpointCount = 5,
            checkpointSpacingM = 110f
        ),
        MissionDef(
            id = "m_tikal_dawn",
            title = "Amanecer Maya en Tikal",
            description = "Explora la selva de Petén y llega a los 4 miradores del Templo Gran Jaguar.",
            mode = GameMode.MISSIONS,
            startDeptId = "peten",
            targetDeptId = "peten",
            rewardQuetzales = 2800L,
            rewardXp = 420L,
            checkpointCount = 4,
            checkpointSpacingM = 95f
        ),
        MissionDef(
            id = "m_atitlan_curvas",
            title = "Descenso a Panajachel",
            description = "Supera las curvas de Sololá sobre el Lago de Atitlán con precisión.",
            mode = GameMode.INTERDEPT,
            startDeptId = "solola",
            targetDeptId = "chimaltenango",
            rewardQuetzales = 2200L,
            rewardXp = 300L,
            checkpointCount = 5,
            checkpointSpacingM = 100f
        ),
        MissionDef(
            id = "m_speed_palin",
            title = "Radar Autopista Palín-Escuintla",
            description = "Supera los 190 km/h en la recta del radar rumbo al Pacífico.",
            mode = GameMode.SPEED_CHALLENGE,
            startDeptId = "escuintla",
            targetDeptId = "suchitepequez",
            rewardQuetzales = 3100L,
            rewardXp = 460L,
            checkpointCount = 3,
            checkpointSpacingM = 140f,
            targetSpeedKmh = 190f
        ),
        MissionDef(
            id = "m_coban_enduro",
            title = "Niebla de Alta Verapaz",
            description = "Conducción bajo lluvia y terracería rumbo a Cobán.",
            mode = GameMode.MISSIONS,
            startDeptId = "alta_verapaz",
            targetDeptId = "baja_verapaz",
            rewardQuetzales = 2600L,
            rewardXp = 390L,
            checkpointCount = 4,
            checkpointSpacingM = 105f
        )
    )

    fun byId(id: String): Department = departments.firstOrNull { it.id == id } ?: departments[1]

    fun missionById(id: String): MissionDef = missions.firstOrNull { it.id == id } ?: missions.first()

    /** Real haversine distance in km between two Guatemalan departments. */
    fun distanceKm(from: Department, to: Department): Int {
        val r = 6371.0
        val dLat = Math.toRadians(to.latitude - from.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(to.latitude)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c * 1.28).toInt().coerceAtLeast(18) // road winding factor
    }
}
