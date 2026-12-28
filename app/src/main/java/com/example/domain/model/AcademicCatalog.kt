package com.example.domain.model

object AcademicCatalog {
    val subjectsByGroup: Map<EducationGroup, List<String>> = mapOf(
        EducationGroup.PRIMARIA to listOf("Lengua", "Matemáticas", "Conocimiento del Medio", "Inglés", "Educación Física", "Plástica y Música"),
        EducationGroup.SECUNDARIA to listOf("Lengua y Literatura", "Matemáticas", "Física y Química", "Biología", "Geografía e Historia", "Inglés", "Tecnología", "Educación Física"),
        EducationGroup.BACHILLERATO to listOf("Filosofía", "Historia de España", "Matemáticas II", "Física", "Química", "Biología", "Economía", "Latín / Arte", "Inglés"),
        EducationGroup.FP to listOf("Fundamentos Técnicos", "Taller Aplicado", "Digitalización", "Sostenibilidad", "Prevención Laboral", "Proyecto Intermodular"),
        EducationGroup.OTHER to listOf("Técnica Principal", "Teoría y Análisis", "Entrenamiento / Práctica", "Expresión y Cultura", "Idiomas Aplicados"),
        EducationGroup.UNIVERSITY to listOf("Fundamentos Disciplinares", "Metodología Científica", "Laboratorio Avanzado", "Seminario de Investigación", "Trabajo Fin de Etapa", "Innovación Internacional")
    )

    val firstNames = listOf(
        "Lucía", "Mateo", "Sofía", "Martín", "Valeria", "Hugo", "Martina", "Daniel",
        "Paula", "Lucas", "Emma", "Alejandro", "Julia", "Leo", "Alma", "Álvaro",
        "Clara", "Diego", "Elena", "Adrián", "Noa", "Pablo", "Vega", "Bruno",
        "Camila", "Nicolás", "Sara", "Gael", "Aitana", "Mario", "Nora", "Iván"
    )

    val lastNames = listOf(
        "García", "Rodríguez", "Martínez", "López", "Sánchez", "González", "Pérez",
        "Gómez", "Fernández", "Ruiz", "Díaz", "Moreno", "Álvarez", "Muñoz", "Romero",
        "Navarro", "Torres", "Domínguez", "Vázquez", "Ramos", "Gil", "Serrano", "Molina",
        "Blanco", "Ortega", "Delgado", "Castro", "Ortiz", "Rubio", "Marín"
    )

    val originCountries = listOf(
        "España", "Portugal", "Francia", "Italia", "Alemania", "Reino Unido",
        "México", "Argentina", "Colombia", "Chile", "Estados Unidos", "Japón", "Corea del Sur", "Brasil"
    )

    val globalCities = listOf(
        GlobalCityPreset("Madrid", "España", 0.0, 1.0, 10, 0.48f, 0.36f),
        GlobalCityPreset("Barcelona", "España", 160_000.0, 1.08, 12, 0.50f, 0.35f),
        GlobalCityPreset("Londres", "Reino Unido", 320_000.0, 1.45, 22, 0.47f, 0.27f),
        GlobalCityPreset("París", "Francia", 290_000.0, 1.32, 18, 0.49f, 0.30f),
        GlobalCityPreset("Múnich", "Alemania", 275_000.0, 1.28, 16, 0.52f, 0.29f),
        GlobalCityPreset("Nueva York", "EE. UU.", 480_000.0, 1.75, 28, 0.27f, 0.34f),
        GlobalCityPreset("Ciudad de México", "México", 190_000.0, 0.92, 20, 0.21f, 0.47f),
        GlobalCityPreset("Buenos Aires", "Argentina", 175_000.0, 0.88, 15, 0.32f, 0.78f),
        GlobalCityPreset("Tokio", "Japón", 450_000.0, 1.60, 26, 0.85f, 0.38f),
        GlobalCityPreset("Singapur", "Singapur", 410_000.0, 1.55, 24, 0.76f, 0.56f),
        GlobalCityPreset("Sídney", "Australia", 360_000.0, 1.40, 17, 0.88f, 0.76f)
    )

    val researchTree = listOf(
        ResearchNode(
            id = "res_digital_class",
            title = "Aulas Digitales Adaptativas",
            area = "Pedagogía",
            cost = 25_000.0,
            requiredPoints = 100.0,
            benefitSummary = "+12% rendimiento académico y +8% satisfacción estudiantil",
            reputationReward = 3.5,
            grantReward = 18_000.0
        ),
        ResearchNode(
            id = "res_solar_campus",
            title = "Micro-red Solar de Campus",
            area = "Sostenibilidad",
            cost = 40_000.0,
            requiredPoints = 160.0,
            benefitSummary = "-20% gasto en electricidad y mantenimiento",
            reputationReward = 4.2,
            grantReward = 30_000.0
        ),
        ResearchNode(
            id = "res_robotics_fp",
            title = "Robótica y Fabricación FP",
            area = "Ingeniería",
            cost = 55_000.0,
            requiredPoints = 220.0,
            benefitSummary = "+15% demanda FP/Universidad y patentes activas",
            reputationReward = 5.0,
            grantReward = 45_000.0
        ),
        ResearchNode(
            id = "res_biomed",
            title = "Simulación Biomédica",
            area = "Ciencias de la Salud",
            cost = 85_000.0,
            requiredPoints = 320.0,
            benefitSummary = "Habilita subvenciones de hospital universitario",
            reputationReward = 7.5,
            grantReward = 80_000.0
        ),
        ResearchNode(
            id = "res_quantum",
            title = "Computación Cuántica Aplicada",
            area = "Tecnología",
            cost = 120_000.0,
            requiredPoints = 460.0,
            benefitSummary = "+25% financiación científica internacional",
            reputationReward = 10.0,
            grantReward = 120_000.0
        ),
        ResearchNode(
            id = "res_astrophysics",
            title = "Astrofísica e Instrumentación",
            area = "Astronomía",
            cost = 150_000.0,
            requiredPoints = 580.0,
            benefitSummary = "Publicaciones de élite y congresos globales",
            reputationReward = 12.0,
            grantReward = 160_000.0
        )
    )
}
