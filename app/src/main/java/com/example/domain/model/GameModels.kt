package com.example.domain.model

enum class GameMode(val label: String, val description: String, val initialCash: Double) {
    CAREER(
        label = "Carrera",
        description = "Comienza con un colegio pequeño y construye un imperio internacional.",
        initialCash = 250_000.0
    ),
    SANDBOX(
        label = "Sandbox",
        description = "Presupuesto ilimitado y construcción libre desde el primer día.",
        initialCash = 99_999_999.0
    ),
    REALISTIC(
        label = "Realista",
        description = "Economía estricta, costes reales, impuestos y gestión académica detallada.",
        initialCash = 120_000.0
    ),
    CHALLENGES(
        label = "Desafíos",
        description = "Supera hitos académicos, auditorías y metas de expansión.",
        initialCash = 180_000.0
    ),
    WORLD_MANAGEMENT(
        label = "Gestión Mundial",
        description = "Coordina sedes internacionales desde el inicio en varios países.",
        initialCash = 650_000.0
    )
}

enum class GraphicQuality(
    val label: String,
    val maxVisibleActors: Int,
    val shadowsEnabled: Boolean,
    val weatherParticleFactor: Float,
    val drawDistance: Float
) {
    LOW("Baja", 14, false, 0.35f, 70f),
    MEDIUM("Media", 28, true, 0.65f, 95f),
    HIGH("Alta", 48, true, 1.0f, 130f),
    ULTRA("Ultra", 72, true, 1.35f, 165f)
}

enum class CameraMode(val label: String) {
    AERIAL("Aérea"),
    FREE("Libre"),
    FOLLOW_CHARACTER("Seguir"),
    BUILDING("Edificio"),
    BUILD("Construir"),
    MANAGEMENT("Gestión")
}

enum class WeatherType(val label: String, val outdoorMultiplier: Float, val maintenanceMultiplier: Float) {
    SUNNY("Soleado", 1.1f, 1.0f),
    CLOUDY("Nublado", 1.0f, 1.0f),
    RAIN("Lluvia", 0.55f, 1.2f),
    SNOW("Nieve", 0.4f, 1.35f),
    FOG("Niebla", 0.75f, 1.05f),
    WIND("Viento fuerte", 0.7f, 1.15f),
    STORM("Tormenta", 0.25f, 1.55f)
}

enum class Season(val label: String, val baseTempC: Int) {
    WINTER("Invierno", 6),
    SPRING("Primavera", 17),
    SUMMER("Verano", 28),
    AUTUMN("Otoño", 14)
}

enum class EducationGroup(val label: String) {
    PRIMARIA("Educación Primaria"),
    SECUNDARIA("Educación Secundaria"),
    BACHILLERATO("Bachillerato"),
    FP("Formación Profesional"),
    OTHER("Artísticas, Deportivas e Idiomas"),
    UNIVERSITY("Universidad y Posgrado")
}

enum class EducationStage(
    val group: EducationGroup,
    val label: String,
    val shortLabel: String,
    val baseTuitionPerMonth: Double,
    val defaultAgeMin: Int,
    val defaultAgeMax: Int
) {
    PRIM_1(EducationGroup.PRIMARIA, "1.º Primaria", "1.º Prim", 140.0, 6, 7),
    PRIM_2(EducationGroup.PRIMARIA, "2.º Primaria", "2.º Prim", 140.0, 7, 8),
    PRIM_3(EducationGroup.PRIMARIA, "3.º Primaria", "3.º Prim", 150.0, 8, 9),
    PRIM_4(EducationGroup.PRIMARIA, "4.º Primaria", "4.º Prim", 150.0, 9, 10),
    PRIM_5(EducationGroup.PRIMARIA, "5.º Primaria", "5.º Prim", 160.0, 10, 11),
    PRIM_6(EducationGroup.PRIMARIA, "6.º Primaria", "6.º Prim", 160.0, 11, 12),

    ESO_1(EducationGroup.SECUNDARIA, "1.º ESO", "1.º ESO", 210.0, 12, 13),
    ESO_2(EducationGroup.SECUNDARIA, "2.º ESO", "2.º ESO", 210.0, 13, 14),
    ESO_3(EducationGroup.SECUNDARIA, "3.º ESO", "3.º ESO", 225.0, 14, 15),
    ESO_4(EducationGroup.SECUNDARIA, "4.º ESO", "4.º ESO", 230.0, 15, 16),

    BACH_1_SCI(EducationGroup.BACHILLERATO, "1.º Bachillerato Ciencias", "1.º Bach C", 290.0, 16, 17),
    BACH_1_HUM(EducationGroup.BACHILLERATO, "1.º Bachillerato Humanidades", "1.º Bach H", 290.0, 16, 17),
    BACH_1_ART(EducationGroup.BACHILLERATO, "1.º Bachillerato Artes", "1.º Bach A", 300.0, 16, 17),
    BACH_2_SCI(EducationGroup.BACHILLERATO, "2.º Bachillerato Ciencias", "2.º Bach C", 310.0, 17, 18),
    BACH_2_HUM(EducationGroup.BACHILLERATO, "2.º Bachillerato Humanidades", "2.º Bach H", 310.0, 17, 18),
    BACH_2_ART(EducationGroup.BACHILLERATO, "2.º Bachillerato Artes", "2.º Bach A", 320.0, 17, 18),

    FP_BASIC(EducationGroup.FP, "FP Básica", "FPB", 180.0, 15, 17),
    FP_MEDIUM(EducationGroup.FP, "Grado Medio", "CFGM", 260.0, 16, 19),
    FP_SUPERIOR(EducationGroup.FP, "Grado Superior", "CFGS", 340.0, 18, 22),
    FP_SPEC(EducationGroup.FP, "Curso Especialización", "CE FP", 420.0, 19, 25),

    ARTS(EducationGroup.OTHER, "Enseñanzas Artísticas", "Arte", 280.0, 10, 24),
    SPORTS(EducationGroup.OTHER, "Enseñanzas Deportivas", "Deporte", 270.0, 10, 24),
    LANG_A1_B2(EducationGroup.OTHER, "Idiomas A1–B2", "Idm A1-B2", 190.0, 8, 50),
    LANG_C1_C2(EducationGroup.OTHER, "Idiomas C1–C2", "Idm C1-C2", 240.0, 14, 55),

    UNI_DEGREE(EducationGroup.UNIVERSITY, "Grado Universitario", "Grado", 520.0, 18, 24),
    UNI_MASTER(EducationGroup.UNIVERSITY, "Máster Universitario", "Máster", 780.0, 22, 32),
    UNI_PHD(EducationGroup.UNIVERSITY, "Doctorado", "PhD", 640.0, 24, 36),
    UNI_POSTDOC(EducationGroup.UNIVERSITY, "Postdoctorado", "Postdoc", 900.0, 27, 45)
}

enum class FacilityCategory(val label: String) {
    ACADEMIC("Docencia"),
    SCIENCE("Ciencia y Lab"),
    SPORTS("Deporte"),
    SERVICES("Servicios"),
    ADMIN("Dirección"),
    DECOR("Exterior")
}

enum class FacilityType(
    val label: String,
    val category: FacilityCategory,
    val cost: Double,
    val maintenancePerDay: Double,
    val studentCapacity: Int,
    val widthCells: Int,
    val depthCells: Int,
    val defaultFloors: Int,
    val maxFloors: Int,
    val facadeColorHex: Long,
    val roofColorHex: Long,
    val hasPitchedRoof: Boolean,
    val reputationBonus: Double,
    val incomePerDay: Double = 0.0,
    val researchPower: Double = 0.0
) {
    CLASSROOM("Aula ordinaria", FacilityCategory.ACADEMIC, 18_000.0, 95.0, 30, 3, 2, 1, 5, 0xFFEAE2D3, 0xFF8C3B2B, true, 0.8),
    SPECIAL_CLASSROOM("Aula especializada", FacilityCategory.ACADEMIC, 28_000.0, 140.0, 26, 3, 2, 1, 4, 0xFFDCE6F2, 0xFF2E4D73, false, 1.4),
    PHYSICS_LAB("Lab. Física", FacilityCategory.SCIENCE, 48_000.0, 230.0, 22, 3, 3, 1, 3, 0xFFC5D5E4, 0xFF1F3A52, false, 2.2, researchPower = 2.5),
    CHEMISTRY_LAB("Lab. Química", FacilityCategory.SCIENCE, 52_000.0, 250.0, 22, 3, 3, 1, 3, 0xFFD2E5E0, 0xFF1E5649, false, 2.3, researchPower = 2.8),
    BIOLOGY_LAB("Lab. Biología", FacilityCategory.SCIENCE, 50_000.0, 240.0, 22, 3, 3, 1, 3, 0xFFDCEBD5, 0xFF2E6B38, false, 2.3, researchPower = 2.6),
    COMPUTER_LAB("Aula informática", FacilityCategory.ACADEMIC, 42_000.0, 210.0, 28, 3, 2, 1, 4, 0xFFCFD8E6, 0xFF25354D, false, 2.0, researchPower = 1.6),
    LIBRARY("Biblioteca", FacilityCategory.ACADEMIC, 45_000.0, 190.0, 80, 4, 3, 2, 4, 0xFFE4D8C1, 0xFF6B3F2E, true, 3.2, researchPower = 1.4),
    STUDY_ROOM("Sala de estudio", FacilityCategory.ACADEMIC, 22_000.0, 90.0, 35, 2, 2, 1, 3, 0xFFECE6DA, 0xFF5D534A, false, 1.1),
    FP_WORKSHOP("Taller de FP", FacilityCategory.SCIENCE, 56_000.0, 260.0, 28, 4, 3, 1, 2, 0xFFD4C9BD, 0xFF474E57, false, 2.0),
    GYMNASIUM("Gimnasio", FacilityCategory.SPORTS, 62_000.0, 280.0, 100, 5, 3, 1, 1, 0xFFE3DDD5, 0xFF265D73, false, 2.8),
    POOL("Piscina cubierta", FacilityCategory.SPORTS, 88_000.0, 390.0, 60, 5, 3, 1, 1, 0xFFCCE7F0, 0xFF0E6C8F, false, 3.6),
    SPORTS_COURT("Pista deportiva", FacilityCategory.SPORTS, 24_000.0, 65.0, 60, 4, 3, 0, 1, 0xFF2B7A54, 0xFF2B7A54, false, 1.8),
    DINING_HALL("Comedor", FacilityCategory.SERVICES, 38_000.0, 180.0, 120, 4, 2, 1, 2, 0xFFF0E1CE, 0xFFA35B2B, true, 1.7, incomePerDay = 480.0),
    CAFETERIA("Cafetería", FacilityCategory.SERVICES, 26_000.0, 130.0, 50, 2, 2, 1, 2, 0xFFEEDCC8, 0xFF8A4B38, true, 1.4, incomePerDay = 340.0),
    RESIDENCE("Residencia", FacilityCategory.SERVICES, 95_000.0, 320.0, 80, 4, 3, 3, 6, 0xFFE5DFD5, 0xFF42556B, false, 3.0, incomePerDay = 1_250.0),
    AUDITORIUM("Auditorio", FacilityCategory.ACADEMIC, 110_000.0, 340.0, 240, 5, 4, 2, 2, 0xFFDFD6CC, 0xFF6E2C3B, true, 4.5),
    ASSEMBLY_HALL("Salón de actos", FacilityCategory.ACADEMIC, 64_000.0, 210.0, 150, 4, 3, 1, 2, 0xFFE6DED4, 0xFF5D3A3A, true, 2.9),
    TEACHERS_LOUNGE("Sala de profesores", FacilityCategory.ADMIN, 20_000.0, 95.0, 0, 2, 2, 1, 2, 0xFFE3E0D8, 0xFF4E5D6C, false, 1.2),
    OFFICE("Despacho", FacilityCategory.ADMIN, 14_000.0, 65.0, 0, 2, 2, 1, 3, 0xFFEBEDF0, 0xFF3E4C5E, false, 0.7),
    SECRETARIAT("Secretaría", FacilityCategory.ADMIN, 22_000.0, 110.0, 0, 3, 2, 1, 3, 0xFFE7E2D9, 0xFF34495E, false, 1.3),
    DIRECTION("Dirección General", FacilityCategory.ADMIN, 46_000.0, 185.0, 0, 3, 3, 2, 4, 0xFFEAE2CF, 0xFF1A365D, true, 3.1),
    MEDICAL_CENTER("Centro médico", FacilityCategory.SERVICES, 54_000.0, 260.0, 0, 3, 2, 1, 2, 0xFFF2F6F8, 0xFF0E7490, false, 2.8),
    RESEARCH_CENTER("Centro investigación", FacilityCategory.SCIENCE, 140_000.0, 540.0, 40, 5, 4, 2, 5, 0xFFC7D6E8, 0xFF162E4D, false, 6.0, researchPower = 9.0),
    UNI_HOSPITAL("Hospital universitario", FacilityCategory.SCIENCE, 260_000.0, 980.0, 90, 6, 4, 3, 6, 0xFFE6EEF2, 0xFF0F4C5C, false, 9.5, incomePerDay = 1_900.0, researchPower = 12.0),
    OBSERVATORY("Observatorio astron.", FacilityCategory.SCIENCE, 190_000.0, 620.0, 25, 3, 3, 3, 3, 0xFFD9DEE6, 0xFF324766, false, 7.8, researchPower = 11.0),
    TECH_CENTER("Centro tecnológico", FacilityCategory.SCIENCE, 175_000.0, 680.0, 65, 5, 3, 2, 5, 0xFFBFCFE0, 0xFF0F2B46, false, 7.2, researchPower = 10.5),
    GARDEN_PLAZA("Plaza y jardines", FacilityCategory.DECOR, 9_500.0, 28.0, 0, 2, 2, 0, 1, 0xFF4CA96B, 0xFF4CA96B, false, 1.5)
}

enum class StaffRole(val label: String, val monthlySalary: Double, val isTeaching: Boolean) {
    TEACHER("Profesor/a", 2_600.0, true),
    DIRECTOR("Director/a", 4_900.0, false),
    DEPT_HEAD("Jefe de departamento", 3_400.0, true),
    ADMIN("Administrativo/a", 1_950.0, false),
    COUNSELOR("Orientador/a", 2_750.0, false),
    PSYCHOPEDAGOGUE("Psicopedagogo/a", 2_900.0, false),
    RESEARCHER("Investigador/a", 3_600.0, false),
    LIBRARIAN("Bibliotecario/a", 2_100.0, false),
    IT_TECH("Técnico informático", 2_450.0, false),
    CLEANER("Personal limpieza", 1_650.0, false),
    MAINTENANCE("Mantenimiento", 2_050.0, false),
    SECURITY("Seguridad", 1_900.0, false),
    MEDICAL("Personal sanitario", 3_150.0, false)
}

enum class DepartmentType(val label: String, val baseBudget: Double) {
    SECRETARIAT("Secretaría", 3_200.0),
    DIRECTION("Dirección", 6_500.0),
    ACADEMIC_HEAD("Jefatura de estudios", 4_100.0),
    ADMISSIONS("Admisiones", 2_800.0),
    GUIDANCE("Orientación", 3_000.0),
    HR("Recursos humanos", 3_400.0),
    FINANCE("Administración económica", 4_200.0),
    LIBRARY("Biblioteca", 2_900.0),
    DINING("Comedor", 5_400.0),
    TRANSPORT("Transporte escolar", 4_800.0),
    MEDICAL("Servicios médicos", 3_800.0),
    MAINTENANCE("Mantenimiento", 4_600.0),
    RESEARCH("Investigación", 7_200.0),
    INTERNATIONAL("Relaciones internacionales", 5_100.0)
}

enum class EventCategory(val label: String) {
    ACADEMIC("Académico"),
    EDUCATIONAL("Educativo"),
    INSTITUTIONAL("Institucional"),
    SPORTS("Deportivo"),
    CULTURAL("Cultural"),
    SCIENTIFIC("Científico"),
    ADMINISTRATIVE("Administrativo")
}

enum class EvaluationType(val label: String, val defaultWeight: Float) {
    INITIAL("Evaluación inicial", 0.05f),
    CONTINUOUS("Evaluación continua", 0.25f),
    TRIMESTER("Evaluación trimestral", 0.20f),
    MIDTERM("Examen parcial", 0.15f),
    FINAL("Examen final", 0.20f),
    RECOVERY("Recuperación", 0.0f),
    EXTRAORDINARY("Extraordinaria", 0.0f),
    ASSIGNMENT("Trabajos", 0.05f),
    PRACTICE("Prácticas", 0.05f),
    PROJECT("Proyectos", 0.05f)
}

enum class BuildTool {
    NONE,
    PLACE_BUILDING,
    BUY_LAND,
    DEMOLISH,
    ADD_FLOOR
}

data class OfflineReport(
    val elapsedSeconds: Long,
    val daysAdvanced: Int,
    val income: Double,
    val expenses: Double,
    val netBalance: Double,
    val newEnrollments: Int,
    val graduations: Int,
    val evaluationsCompleted: Int,
    val eventsHeld: Int,
    val incidents: Int,
    val researchProgressDelta: Double,
    val reputationDelta: Double
)

data class GlobalCityPreset(
    val city: String,
    val country: String,
    val openCost: Double,
    val tuitionFactor: Double,
    val demandBonus: Int,
    val mapXFraction: Float,
    val mapYFraction: Float
)

data class ResearchNode(
    val id: String,
    val title: String,
    val area: String,
    val cost: Double,
    val requiredPoints: Double,
    val benefitSummary: String,
    val reputationReward: Double,
    val grantReward: Double
)
