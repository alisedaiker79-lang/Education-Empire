package com.example.domain.simulation

import com.example.data.db.*
import com.example.domain.model.*
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class InitialWorldBundle(
    val save: SaveGameEntity,
    val campuses: List<CampusEntity>,
    val plots: List<LandPlotEntity>,
    val buildings: List<BuildingEntity>,
    val students: List<StudentEntity>,
    val staff: List<StaffEntity>,
    val events: List<AcademicEventEntity>,
    val transactions: List<TransactionEntity>,
    val research: List<ResearchProjectEntity>,
    val welcomeComm: CommunicationEntity,
    val initialAttendance: AttendanceRecordEntity
)

data class OfflineSimulationResult(
    val updatedSave: SaveGameEntity,
    val updatedStudents: List<StudentEntity>,
    val updatedEvents: List<AcademicEventEntity>,
    val updatedResearch: List<ResearchProjectEntity>,
    val newTransactions: List<TransactionEntity>,
    val report: OfflineReport
)

data class ScheduleSlot(
    val dayOfWeek: String,
    val timeRange: String,
    val subject: String,
    val teacherName: String,
    val roomName: String,
    val groupCode: String
)

object SimulationEngine {

    const val GRID_WIDTH = 24
    const val GRID_DEPTH = 24

    fun createPlotsForCampus(saveId: String, campusId: String): List<LandPlotEntity> {
        // 3x3 parcels of 8x8 cells = 24x24 campus grid. Center parcel is owned from start!
        val plots = mutableListOf<LandPlotEntity>()
        var idx = 0
        for (pz in 0 until 3) {
            for (px in 0 until 3) {
                val isCenter = (px == 1 && pz == 1)
                val isAdjacent = (abs(px - 1) + abs(pz - 1) == 1)
                val price = when {
                    isCenter -> 0.0
                    isAdjacent -> 42_000.0
                    else -> 68_000.0
                }
                plots.add(
                    LandPlotEntity(
                        id = "plt_${campusId}_${idx++}",
                        saveId = saveId,
                        campusId = campusId,
                        minX = px * 8,
                        minZ = pz * 8,
                        sizeX = 8,
                        sizeZ = 8,
                        owned = isCenter,
                        price = price
                    )
                )
            }
        }
        return plots
    }

    fun createInitialWorld(
        institutionName: String,
        startYear: Int,
        mode: GameMode,
        cityPreset: GlobalCityPreset,
        nowEpochMs: Long,
        seed: Int = (nowEpochMs and 0x7FFFFFFF).toInt()
    ): InitialWorldBundle {
        val rng = Random(seed)
        val saveId = "sav_${UUID.randomUUID().toString().take(8)}"
        val campusId = "cmp_${UUID.randomUUID().toString().take(8)}"

        val starterBuildings = listOf(
            BuildingEntity(
                id = "bld_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId,
                campusId = campusId,
                facilityType = FacilityType.DIRECTION.name,
                customName = "Rectorado y Dirección",
                gridX = 8, gridZ = 8, rotationDeg = 0, floors = 2,
                facadeColorHex = FacilityType.DIRECTION.facadeColorHex,
                builtAtEpochMs = nowEpochMs
            ),
            BuildingEntity(
                id = "bld_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId,
                campusId = campusId,
                facilityType = FacilityType.CLASSROOM.name,
                customName = "Aulario Norte",
                gridX = 12, gridZ = 8, rotationDeg = 0, floors = 2,
                facadeColorHex = FacilityType.CLASSROOM.facadeColorHex,
                builtAtEpochMs = nowEpochMs
            ),
            BuildingEntity(
                id = "bld_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId,
                campusId = campusId,
                facilityType = FacilityType.LIBRARY.name,
                customName = "Biblioteca Central",
                gridX = 8, gridZ = 12, rotationDeg = 0, floors = 2,
                facadeColorHex = FacilityType.LIBRARY.facadeColorHex,
                builtAtEpochMs = nowEpochMs
            ),
            BuildingEntity(
                id = "bld_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId,
                campusId = campusId,
                facilityType = FacilityType.GARDEN_PLAZA.name,
                customName = "Plaza del Fundador",
                gridX = 13, gridZ = 12, rotationDeg = 0, floors = 0,
                facadeColorHex = FacilityType.GARDEN_PLAZA.facadeColorHex,
                builtAtEpochMs = nowEpochMs
            )
        )

        val plots = createPlotsForCampus(saveId, campusId)
        val staffList = mutableListOf<StaffEntity>()
        val roles = listOf(
            StaffRole.DIRECTOR, StaffRole.TEACHER, StaffRole.TEACHER,
            StaffRole.TEACHER, StaffRole.LIBRARIAN, StaffRole.ADMIN,
            StaffRole.CLEANER, StaffRole.MAINTENANCE
        )
        roles.forEachIndexed { i, role ->
            staffList.add(generateStaffMember(saveId, campusId, role, rng, i))
        }

        val initialStages = listOf(
            EducationStage.PRIM_1, EducationStage.PRIM_2, EducationStage.PRIM_3,
            EducationStage.PRIM_4, EducationStage.PRIM_5, EducationStage.PRIM_6,
            EducationStage.ESO_1, EducationStage.ESO_2, EducationStage.ESO_3, EducationStage.ESO_4
        )
        val tutorNames = staffList.filter {
            val r = StaffRole.valueOf(it.role)
            r.isTeaching || r == StaffRole.DIRECTOR
        }.map { it.fullName }

        val students = (0 until 42).map { i ->
            val st = initialStages[i % initialStages.size]
            generateStudent(saveId, campusId, st, tutorNames, rng)
        }

        val campuses = mutableListOf(
            CampusEntity(
                id = campusId,
                saveId = saveId,
                name = "$institutionName ${cityPreset.city}",
                country = cityPreset.country,
                city = cityPreset.city,
                budget = mode.initialCash,
                reputation = 34.0,
                mapXFraction = cityPreset.mapXFraction,
                mapYFraction = cityPreset.mapYFraction
            )
        )

        val extraPlots = mutableListOf<LandPlotEntity>()
        val extraBuildings = mutableListOf<BuildingEntity>()
        if (mode == GameMode.WORLD_MANAGEMENT) {
            val secondCity = AcademicCatalog.globalCities.firstOrNull { it.city != cityPreset.city }
            if (secondCity != null) {
                val c2Id = "cmp_${UUID.randomUUID().toString().take(8)}"
                campuses.add(
                    CampusEntity(
                        id = c2Id,
                        saveId = saveId,
                        name = "$institutionName ${secondCity.city}",
                        country = secondCity.country,
                        city = secondCity.city,
                        budget = 150_000.0,
                        reputation = 28.0,
                        mapXFraction = secondCity.mapXFraction,
                        mapYFraction = secondCity.mapYFraction
                    )
                )
                extraPlots.addAll(createPlotsForCampus(saveId, c2Id))
                extraBuildings.add(
                    BuildingEntity(
                        id = "bld_${UUID.randomUUID().toString().take(8)}",
                        saveId = saveId,
                        campusId = c2Id,
                        facilityType = FacilityType.CLASSROOM.name,
                        customName = "Pabellón ${secondCity.city}",
                        gridX = 10, gridZ = 10, rotationDeg = 0, floors = 2,
                        facadeColorHex = FacilityType.CLASSROOM.facadeColorHex,
                        builtAtEpochMs = nowEpochMs
                    )
                )
            }
        }

        val events = listOf(
            AcademicEventEntity(
                id = "ev_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId, campusId = campusId,
                title = "Ceremonia de Inauguración",
                category = EventCategory.INSTITUTIONAL.name,
                scheduledDayOffset = 1, durationHours = 3,
                locationName = "Plaza del Fundador",
                participantsCount = 120, budget = 2_500.0,
                responsibleStaff = tutorNames.firstOrNull() ?: "Dirección",
                status = "UPCOMING"
            ),
            AcademicEventEntity(
                id = "ev_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId, campusId = campusId,
                title = "Evaluación Inicial del Curso",
                category = EventCategory.ACADEMIC.name,
                scheduledDayOffset = 4, durationHours = 4,
                locationName = "Aulario Norte",
                participantsCount = students.size, budget = 400.0,
                responsibleStaff = tutorNames.lastOrNull() ?: "Jefatura de estudios",
                status = "UPCOMING"
            ),
            AcademicEventEntity(
                id = "ev_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId, campusId = campusId,
                title = "Jornada de Puertas Abiertas",
                category = EventCategory.EDUCATIONAL.name,
                scheduledDayOffset = 10, durationHours = 6,
                locationName = "Campus completo",
                participantsCount = 240, budget = 1_800.0,
                responsibleStaff = "Secretaría",
                status = "UPCOMING"
            )
        )

        val research = AcademicCatalog.researchTree.map { node ->
            ResearchProjectEntity(
                id = "rp_${saveId}_${node.id}",
                saveId = saveId,
                nodeId = node.id,
                title = node.title,
                progressPoints = 0.0,
                requiredPoints = node.requiredPoints,
                funded = false,
                completed = false
            )
        }

        val allBuildings = starterBuildings + extraBuildings
        val dailyIncome = calculateDailyIncome(students, allBuildings, 34.0)
        val dailyExpense = calculateDailyExpenses(staffList, allBuildings, 0.0, WeatherType.SUNNY, false)

        val save = SaveGameEntity(
            id = saveId,
            institutionName = institutionName,
            startYear = startYear,
            gameMode = mode.name,
            realCreatedAtEpochMs = nowEpochMs,
            lastSimulatedEpochMs = nowEpochMs,
            cash = mode.initialCash,
            loanBalance = 0.0,
            reputation = 34.0,
            researchPoints = 0.0,
            activeCampusId = campusId,
            weatherType = WeatherType.SUNNY.name,
            temperatureC = 14,
            totalStudentsGraduated = 0,
            totalEventsHeld = 0,
            enabledStagesCsv = initialStages.joinToString(",") { it.name },
            dailyIncomeEstimate = dailyIncome,
            dailyExpenseEstimate = dailyExpense
        )

        val initTx = listOf(
            TransactionEntity(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                saveId = saveId,
                campusId = campusId,
                timestampMs = nowEpochMs,
                category = "Capital Fundacional",
                description = "Fondo inicial (${mode.label})",
                amount = mode.initialCash
            )
        )

        val welcomeComm = CommunicationEntity(
            id = "com_${UUID.randomUUID().toString().take(8)}",
            saveId = saveId,
            timestampMs = nowEpochMs,
            type = "INSTITUCIONAL",
            title = "Bienvenido a $institutionName",
            body = "El campus abre sus puertas el 1 de enero de $startYear con reloj real 1:1. Expande terrenos, construye nuevas instalaciones y dirige tu imperio educativo."
        )

        val attendance = AttendanceRecordEntity(
            id = "att_${nowEpochMs}",
            saveId = saveId,
            campusId = campusId,
            dateLabel = "01/01/$startYear",
            presentCount = 39,
            absentCount = 1,
            lateCount = 2,
            justifiedCount = 1
        )

        return InitialWorldBundle(
            save = save,
            campuses = campuses,
            plots = plots + extraPlots,
            buildings = allBuildings,
            students = students,
            staff = staffList,
            events = events,
            transactions = initTx,
            research = research,
            welcomeComm = welcomeComm,
            initialAttendance = attendance
        )
    }

    fun generateStudent(
        saveId: String,
        campusId: String,
        stage: EducationStage,
        tutors: List<String>,
        rng: Random = Random.Default
    ): StudentEntity {
        val f = AcademicCatalog.firstNames.random(rng)
        val l1 = AcademicCatalog.lastNames.random(rng)
        val l2 = AcademicCatalog.lastNames.random(rng)
        val ageRange = max(1, stage.defaultAgeMax - stage.defaultAgeMin + 1)
        val age = stage.defaultAgeMin + rng.nextInt(ageRange)
        val group = listOf("A", "B", "C").random(rng)
        val scholarship = if (rng.nextFloat() < 0.14f) listOf(25, 50, 100).random(rng) else 0
        return StudentEntity(
            id = "stu_${UUID.randomUUID().toString().take(8)}",
            saveId = saveId,
            campusId = campusId,
            fullName = "$f $l1 $l2",
            age = age,
            originCountry = AcademicCatalog.originCountries.random(rng),
            stage = stage.name,
            groupCode = group,
            tutorName = tutors.randomOrNull(rng) ?: "Tutoría General",
            tuitionMonthly = stage.baseTuitionPerMonth,
            averageGrade = (5.4f + rng.nextFloat() * 4.1f).coerceIn(1f, 10f),
            attendanceRate = (86f + rng.nextFloat() * 14f).coerceIn(50f, 100f),
            satisfaction = (68f + rng.nextFloat() * 28f).coerceIn(20f, 100f),
            scholarshipPercent = scholarship,
            status = "ACTIVE"
        )
    }

    fun generateStaffMember(
        saveId: String,
        campusId: String,
        role: StaffRole,
        rng: Random = Random.Default,
        seedIndex: Int = 0
    ): StaffEntity {
        val f = AcademicCatalog.firstNames.random(rng)
        val l = AcademicCatalog.lastNames.random(rng)
        val specialties = when (role) {
            StaffRole.TEACHER, StaffRole.DEPT_HEAD -> listOf("Matemáticas", "Lengua", "Física y Química", "Biología", "Idiomas", "Informática", "Historia", "Tecnología FP")
            StaffRole.RESEARCHER -> listOf("Biotecnología", "IA Aplicada", "Energías Renovables", "Astrofísica", "Pedagogía")
            else -> listOf(role.label)
        }
        val exp = 1 + rng.nextInt(18)
        val qualification = when {
            role == StaffRole.RESEARCHER || role == StaffRole.DIRECTOR -> "Doctorado"
            role.isTeaching -> listOf("Grado", "Máster", "Doctorado").random(rng)
            else -> "Certificación Profesional"
        }
        return StaffEntity(
            id = "stf_${UUID.randomUUID().toString().take(8)}_$seedIndex",
            saveId = saveId,
            campusId = campusId,
            fullName = "$f $l",
            role = role.name,
            specialty = specialties.random(rng),
            qualification = qualification,
            experienceYears = exp,
            monthlySalary = role.monthlySalary * (1.0 + exp * 0.015),
            productivity = (72f + rng.nextFloat() * 26f).coerceIn(40f, 100f),
            satisfaction = (70f + rng.nextFloat() * 26f).coerceIn(30f, 100f),
            status = "ACTIVE"
        )
    }

    fun getFootprint(facility: FacilityType, rotationDeg: Int): Pair<Int, Int> {
        return if (rotationDeg % 180 == 0) {
            facility.widthCells to facility.depthCells
        } else {
            facility.depthCells to facility.widthCells
        }
    }

    fun canPlaceBuilding(
        facility: FacilityType,
        gridX: Int,
        gridZ: Int,
        rotationDeg: Int,
        plots: List<LandPlotEntity>,
        existingBuildings: List<BuildingEntity>
    ): Boolean {
        val (w, d) = getFootprint(facility, rotationDeg)
        if (gridX < 0 || gridZ < 0 || gridX + w > GRID_WIDTH || gridZ + d > GRID_DEPTH) return false

        // Every cell of footprint must belong to an owned plot
        for (cz in gridZ until gridZ + d) {
            for (cx in gridX until gridX + w) {
                val ownedCell = plots.any { p ->
                    p.owned && cx >= p.minX && cx < p.minX + p.sizeX && cz >= p.minZ && cz < p.minZ + p.sizeZ
                }
                if (!ownedCell) return false
            }
        }

        // Check AABB collision against existing buildings
        for (b in existingBuildings) {
            val bf = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: continue
            val (bw, bd) = getFootprint(bf, b.rotationDeg)
            val overlapX = gridX < b.gridX + bw && gridX + w > b.gridX
            val overlapZ = gridZ < b.gridZ + bd && gridZ + d > b.gridZ
            if (overlapX && overlapZ) return false
        }
        return true
    }

    fun calculateStudentCapacity(buildings: List<BuildingEntity>): Int {
        return buildings.sumOf { b ->
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: return@sumOf 0
            val floorMult = max(1, b.floors)
            when (f) {
                FacilityType.CLASSROOM, FacilityType.SPECIAL_CLASSROOM,
                FacilityType.COMPUTER_LAB, FacilityType.PHYSICS_LAB,
                FacilityType.CHEMISTRY_LAB, FacilityType.BIOLOGY_LAB,
                FacilityType.STUDY_ROOM, FacilityType.RESIDENCE -> f.studentCapacity * floorMult
                else -> f.studentCapacity
            }
        }
    }

    fun calculateResearchPower(buildings: List<BuildingEntity>, staff: List<StaffEntity>): Double {
        val bPower = buildings.sumOf { b ->
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: return@sumOf 0.0
            f.researchPower * max(1, b.floors)
        }
        val sPower = staff.count { it.role == StaffRole.RESEARCHER.name } * 6.5
        return bPower + sPower
    }

    fun calculateDailyIncome(
        students: List<StudentEntity>,
        buildings: List<BuildingEntity>,
        reputation: Double
    ): Double {
        val active = students.filter { it.status == "ACTIVE" }
        val tuitionDaily = active.sumOf { s ->
            s.tuitionMonthly * (1.0 - s.scholarshipPercent / 100.0) / 30.0
        }
        val serviceIncome = buildings.sumOf { b ->
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: return@sumOf 0.0
            f.incomePerDay
        }
        val publicGrant = reputation * 14.0
        return tuitionDaily + serviceIncome + publicGrant
    }

    fun calculateDailyExpenses(
        staff: List<StaffEntity>,
        buildings: List<BuildingEntity>,
        loanBalance: Double,
        weather: WeatherType,
        solarResearched: Boolean
    ): Double {
        val salariesDaily = staff.sumOf { it.monthlySalary / 30.0 }
        val maintenanceDaily = buildings.sumOf { b ->
            val f = runCatching { FacilityType.valueOf(b.facilityType) }.getOrNull() ?: return@sumOf 0.0
            f.maintenancePerDay * (1.0 + max(0, b.floors - 1) * 0.28)
        } * weather.maintenanceMultiplier * (if (solarResearched) 0.80 else 1.0)
        val utilities = (buildings.size * 42.0) * (if (solarResearched) 0.80 else 1.0)
        val loanInterest = (loanBalance * 0.065) / 365.0
        return salariesDaily + maintenanceDaily + utilities + loanInterest
    }

    fun pickNextWeather(season: Season, rng: Random = Random.Default): WeatherType {
        val roll = rng.nextFloat()
        return when (season) {
            Season.WINTER -> when {
                roll < 0.22f -> WeatherType.SNOW
                roll < 0.44f -> WeatherType.CLOUDY
                roll < 0.62f -> WeatherType.RAIN
                roll < 0.74f -> WeatherType.FOG
                roll < 0.84f -> WeatherType.WIND
                roll < 0.90f -> WeatherType.STORM
                else -> WeatherType.SUNNY
            }
            Season.SUMMER -> when {
                roll < 0.62f -> WeatherType.SUNNY
                roll < 0.80f -> WeatherType.CLOUDY
                roll < 0.90f -> WeatherType.WIND
                roll < 0.96f -> WeatherType.RAIN
                else -> WeatherType.STORM
            }
            Season.SPRING, Season.AUTUMN -> when {
                roll < 0.36f -> WeatherType.SUNNY
                roll < 0.60f -> WeatherType.CLOUDY
                roll < 0.80f -> WeatherType.RAIN
                roll < 0.88f -> WeatherType.FOG
                roll < 0.95f -> WeatherType.WIND
                else -> WeatherType.STORM
            }
        }
    }

    fun simulateOfflineProgress(
        save: SaveGameEntity,
        buildings: List<BuildingEntity>,
        students: List<StudentEntity>,
        staff: List<StaffEntity>,
        events: List<AcademicEventEntity>,
        research: List<ResearchProjectEntity>,
        nowEpochMs: Long,
        rng: Random = Random.Default
    ): OfflineSimulationResult? {
        val elapsedMs = nowEpochMs - save.lastSimulatedEpochMs
        val elapsedSeconds = elapsedMs / 1000L
        if (elapsedSeconds < 20L) return null // Don't spam report for tiny app switches

        val daysFraction = elapsedSeconds / 86_400.0
        val wholeDays = daysFraction.toInt()
        val isSandbox = save.gameMode == GameMode.SANDBOX.name
        val solarDone = research.any { it.nodeId == "res_solar_campus" && it.completed }
        val digitalDone = research.any { it.nodeId == "res_digital_class" && it.completed }

        val dt = RealTimeClock.computeGameDateTime(save.realCreatedAtEpochMs, save.startYear, nowEpochMs)
        val weather = pickNextWeather(dt.season, rng)
        val temp = dt.season.baseTempC + rng.nextInt(-5, 6)

        val dailyIncome = calculateDailyIncome(students, buildings, save.reputation)
        val dailyExpense = calculateDailyExpenses(staff, buildings, save.loanBalance, weather, solarDone)

        val totalIncome = dailyIncome * daysFraction
        val totalExpense = dailyExpense * daysFraction
        val net = totalIncome - totalExpense

        // Research advancement for funded projects
        val rPower = calculateResearchPower(buildings, staff)
        var totalResearchDelta = 0.0
        val updatedResearch = research.map { proj ->
            if (proj.funded && !proj.completed && rPower > 0.0) {
                val delta = rPower * (elapsedSeconds / 3600.0) * 1.6
                totalResearchDelta += delta
                val newProg = proj.progressPoints + delta
                val done = newProg >= proj.requiredPoints
                proj.copy(
                    progressPoints = newProg.coerceAtMost(proj.requiredPoints),
                    completed = done,
                    publications = if (done) proj.publications + 1 else proj.publications,
                    patents = if (done && rng.nextFloat() < 0.6f) proj.patents + 1 else proj.patents
                )
            } else proj
        }

        val completedNow = updatedResearch.count { it.completed } - research.count { it.completed }

        // Events advancement if >= 1 day passed
        var eventsHeld = 0
        val updatedEvents = events.map { ev ->
            if (ev.status == "UPCOMING" && wholeDays >= ev.scheduledDayOffset) {
                eventsHeld++
                ev.copy(status = "COMPLETED")
            } else ev
        }

        // Population updates (aggregated for longer absences)
        val capacity = calculateStudentCapacity(buildings)
        val activeStudents = students.filter { it.status == "ACTIVE" }.toMutableList()
        val newEnrollments = if (wholeDays > 0 && activeStudents.size < capacity) {
            (wholeDays * (1 + (save.reputation / 28).toInt())).coerceAtMost(capacity - activeStudents.size)
        } else 0

        val tutorNames = staff.filter { StaffRole.valueOf(it.role).isTeaching }.map { it.fullName }
        val enabledStages = save.enabledStagesCsv
            .split(",")
            .mapNotNull { runCatching { EducationStage.valueOf(it) }.getOrNull() }
            .ifEmpty { listOf(EducationStage.PRIM_1, EducationStage.ESO_1) }

        val updatedStudents = students.toMutableList()
        repeat(newEnrollments) {
            updatedStudents.add(
                generateStudent(save.id, save.activeCampusId, enabledStages.random(rng), tutorNames, rng)
            )
        }

        val graduations = if (wholeDays >= 7) {
            (wholeDays / 30).coerceAtMost(activeStudents.size / 4)
        } else 0
        val evaluationsCompleted = if (wholeDays >= 3) wholeDays / 3 else 0
        val incidents = if (wholeDays >= 2) (wholeDays / 4).coerceAtMost(6) else 0

        val reputationDelta = (eventsHeld * 1.2) + (completedNow * 3.0) + (if (digitalDone) 0.4 else 0.0) - (incidents * 0.25)
        val newCash = if (isSandbox) save.cash else (save.cash + net)
        val newRep = (save.reputation + reputationDelta).coerceIn(5.0, 100.0)

        val newTxs = mutableListOf<TransactionEntity>()
        if (totalIncome >= 1.0) {
            newTxs.add(
                TransactionEntity(
                    id = "tx_off_inc_${nowEpochMs}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = nowEpochMs,
                    category = "Ingresos offline",
                    description = "Matrículas, servicios y subvenciones (${RealTimeClock.formatElapsedDuration(elapsedSeconds)})",
                    amount = totalIncome
                )
            )
        }
        if (totalExpense >= 1.0) {
            newTxs.add(
                TransactionEntity(
                    id = "tx_off_exp_${nowEpochMs}",
                    saveId = save.id,
                    campusId = save.activeCampusId,
                    timestampMs = nowEpochMs,
                    category = "Gastos offline",
                    description = "Nóminas, suministros y mantenimiento (${RealTimeClock.formatElapsedDuration(elapsedSeconds)})",
                    amount = -totalExpense
                )
            )
        }

        val updatedSave = save.copy(
            lastSimulatedEpochMs = nowEpochMs,
            cash = newCash,
            reputation = newRep,
            researchPoints = save.researchPoints + totalResearchDelta,
            weatherType = weather.name,
            temperatureC = temp,
            totalStudentsGraduated = save.totalStudentsGraduated + graduations,
            totalEventsHeld = save.totalEventsHeld + eventsHeld,
            dailyIncomeEstimate = dailyIncome,
            dailyExpenseEstimate = dailyExpense
        )

        val report = OfflineReport(
            elapsedSeconds = elapsedSeconds,
            daysAdvanced = wholeDays,
            income = totalIncome,
            expenses = totalExpense,
            netBalance = net,
            newEnrollments = newEnrollments,
            graduations = graduations,
            evaluationsCompleted = evaluationsCompleted,
            eventsHeld = eventsHeld,
            incidents = incidents,
            researchProgressDelta = totalResearchDelta,
            reputationDelta = reputationDelta
        )

        return OfflineSimulationResult(
            updatedSave = updatedSave,
            updatedStudents = updatedStudents,
            updatedEvents = updatedEvents,
            updatedResearch = updatedResearch,
            newTransactions = newTxs,
            report = report
        )
    }

    fun generateAutoSchedule(
        buildings: List<BuildingEntity>,
        staff: List<StaffEntity>,
        stages: List<EducationStage>
    ): List<ScheduleSlot> {
        val rooms = buildings.filter {
            val f = runCatching { FacilityType.valueOf(it.facilityType) }.getOrNull()
            f != null && f.category in setOf(FacilityCategory.ACADEMIC, FacilityCategory.SCIENCE)
        }.ifEmpty { buildings }
        val teachers = staff.filter { StaffRole.valueOf(it.role).isTeaching }.ifEmpty { staff }
        val days = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")
        val hours = listOf("09:00–10:00", "10:00–11:00", "11:30–12:30", "12:30–13:30", "15:00–16:00")

        val slots = mutableListOf<ScheduleSlot>()
        if (rooms.isEmpty() || teachers.isEmpty() || stages.isEmpty()) return slots

        var cursor = 0
        for (day in days.take(3)) {
            for (h in hours.take(4)) {
                val stage = stages[cursor % stages.size]
                val subjects = AcademicCatalog.subjectsByGroup[stage.group].orEmpty()
                val subject = subjects.getOrElse(cursor % max(1, subjects.size)) { "Tutoría" }
                val teacher = teachers[cursor % teachers.size]
                val room = rooms[cursor % rooms.size]
                slots.add(
                    ScheduleSlot(
                        dayOfWeek = day,
                        timeRange = h,
                        subject = subject,
                        teacherName = teacher.fullName,
                        roomName = room.customName,
                        groupCode = "${stage.shortLabel} · ${listOf("A", "B")[cursor % 2]}"
                    )
                )
                cursor++
            }
        }
        return slots
    }

    fun formatCurrency(amount: Double): String {
        val rounded = amount.roundToInt()
        val absVal = abs(rounded)
        val formatted = when {
            absVal >= 1_000_000 -> String.format("%.2fM€", rounded / 1_000_000.0)
            absVal >= 10_000 -> String.format("%,d€", rounded)
            else -> String.format("%,d€", rounded)
        }
        return formatted.replace(',', '.')
    }
}
