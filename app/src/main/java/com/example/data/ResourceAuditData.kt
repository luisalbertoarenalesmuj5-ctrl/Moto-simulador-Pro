package com.example.data

enum class LicenseStatus(val label: String) {
    OPEN_FREE("Gratuito · ODbL / Abierto"),
    VERIFY_PAGE("Verificar licencia en Sketchfab"),
    FREE_CITATION("Gratuito · Citar fuente")
}

data class ResourceAuditItem(
    val id: String,
    val title: String,
    val url: String,
    val formatInfo: String,
    val licenseStatus: LicenseStatus,
    val licenseSummary: String,
    val integrationNote: String
)

object ResourceAuditData {
    val items: List<ResourceAuditItem> = listOf(
        ResourceAuditItem(
            id = "geofabrik_gt",
            title = "Geofabrik · Mapa de Guatemala (OSM)",
            url = "https://download.geofabrik.de/central-america/guatemala.html",
            formatInfo = ".osm.pbf · Shapefile (.shp.zip) · GeoPackage (.gpkg.zip)",
            licenseStatus = LicenseStatus.OPEN_FREE,
            licenseSummary = "Open Database License (ODbL 1.0). Descarga gratuita diaria. Requiere atribución a © OpenStreetMap contributors.",
            integrationNote = "No se incrustó el archivo PBF binario completo en este APK. Los 22 departamentos, rutas CA/RN y coordenadas reales están modelados en GuatemalaData.kt."
        ),
        ResourceAuditItem(
            id = "sketchfab_gt_tag",
            title = "Sketchfab · Tag Guatemala",
            url = "https://sketchfab.com/tags/guatemala",
            formatInfo = "GLB / GLTF / OBJ (varía según autor)",
            licenseStatus = LicenseStatus.VERIFY_PAGE,
            licenseSummary = "Licencia individual por modelo (CC-BY, CC-BY-NC o Standard Sketchfab). Solo los autores que habilitan 'Download 3D Model' permiten uso gratuito.",
            integrationNote = "No se descargaron modelos externos automáticamente. Para integrarlos en una futura compilación, verifica la licencia CC de cada autor y optimiza polígonos."
        ),
        ResourceAuditItem(
            id = "sketchfab_fuego",
            title = "Volcán de Fuego 3D (Sketchfab ID)",
            url = "https://sketchfab.com/3d-models/volcan-de-fuego-volcano-guatemala-15419-8ab4349a874e4ca7a5a5d73603547a15",
            formatInfo = "GLB / GLTF (requiere verificación manual en página)",
            licenseStatus = LicenseStatus.VERIFY_PAGE,
            licenseSummary = "El ID específico no devolvió metadatos públicos de descarga automática en la verificación web.",
            integrationNote = "No afirmamos haber integrado el archivo de Sketchfab. El juego renderiza un Volcán de Fuego 3D procedural propio en OpenGL ES con cráter de lava animado."
        ),
        ResourceAuditItem(
            id = "sketchfab_tikal",
            title = "Tikal, Petén 3D (Sketchfab ID)",
            url = "https://sketchfab.com/3d-models/tikal-guatemala-95e4a56826d24f928ee32e62ea9df395",
            formatInfo = "GLB / GLTF (requiere verificación manual en página)",
            licenseStatus = LicenseStatus.VERIFY_PAGE,
            licenseSummary = "El hash específico no expuso licencia descargable en la consulta pública; revisa la página directa o el portal de modelos de Tikal en Sketchfab.",
            integrationNote = "No se descargó el modelo externo. El templo piramidal maya en Petén es una malla 3D procedural original de bajo consumo y altos FPS."
        ),
        ResourceAuditItem(
            id = "opentopography",
            title = "OpenTopography · DEM / SRTM Guatemala",
            url = "https://opentopography.org/",
            formatInfo = "GeoTIFF (SRTM GL1 30 m / GL3 90 m)",
            licenseStatus = LicenseStatus.FREE_CITATION,
            licenseSummary = "Gratuito para investigación, educación y uso comercial citando la fuente NASA / NGA SRTM vía OpenTopography (API key gratuita para descargas masivas).",
            integrationNote = "Los perfiles de altitud reales de los 22 departamentos y volcanes están incorporados localmente. No se incrustó un GeoTIFF pesado para mantener ligero el APK."
        )
    )
}
