package no.nav.familie.ks.sak.kjerne.avstemming

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import no.nav.familie.kontrakter.felles.jsonMapper
import no.nav.familie.ks.sak.common.EnvService
import no.nav.familie.ks.sak.common.TestClockProvider
import no.nav.familie.ks.sak.config.TaskRepositoryWrapper
import no.nav.familie.ks.sak.kjerne.avstemming.domene.GrensesnittavstemmingTaskDto
import no.nav.familie.leader.LeaderClient
import no.nav.familie.prosessering.domene.Task
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

internal class GrensesnittavstemmingSchedulerTest {
    private val taskService = mockk<TaskRepositoryWrapper>()
    private val envService = mockk<EnvService>()

    private val ferdigeTasker = mutableListOf<Task>()
    private val opprettedeTasker = mutableListOf<Task>()

    @BeforeEach
    fun setup() {
        mockkStatic(LeaderClient::class)

        every { LeaderClient.isLeader() } returns true
        every { envService.erLokal() } returns true
        every { taskService.finnTasksMedStatus(any(), any(), any()) } answers { ferdigeTasker.toList() }
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(LeaderClient::class)
    }

    @Test
    fun `skal opprette task fra i går til i dag når det ikke finnes ferdige tasker`() {
        // Arrange
        val onsdag = LocalDate.of(2026, 3, 25)

        // Act
        kjørScheduler(onsdag)

        // Assert
        assertThat(opprettedePerioder()).containsExactly(LocalDate.of(2026, 3, 24) to onsdag)
    }

    @Test
    fun `skal ta med helgen når scheduler kjører på mandag`() {
        // Arrange
        val fredag = LocalDate.of(2026, 3, 27)
        val mandag = LocalDate.of(2026, 3, 30)
        ferdigeTasker.add(lagFerdigTask(fom = LocalDate.of(2026, 3, 26), tom = fredag))

        // Act
        kjørScheduler(mandag)

        // Assert
        assertThat(opprettedePerioder()).containsExactly(fredag to mandag)
    }

    @Test
    fun `skal ikke opprette task på fast helligdag`() {
        // Arrange
        val førsteJuledag = LocalDate.of(2026, 12, 25)

        // Act
        kjørScheduler(førsteJuledag)

        // Assert
        verify(exactly = 0) { taskService.finnTasksMedStatus(any(), any(), any()) }
        assertThat(opprettedeTasker).isEmpty()
    }

    @Test
    fun `skal opprette sammenhengende perioder som aldri slutter etter kjøredagen gjennom påsken`() {
        // Arrange
        val tirsdagFørPåske = LocalDate.of(2026, 3, 31)
        val onsdagFørPåske = LocalDate.of(2026, 4, 1)
        val skjærtorsdag = LocalDate.of(2026, 4, 2)
        val langfredag = LocalDate.of(2026, 4, 3)
        val andrePåskedag = LocalDate.of(2026, 4, 6)
        val tirsdagEtterPåske = LocalDate.of(2026, 4, 7)
        val onsdagEtterPåske = LocalDate.of(2026, 4, 8)
        val kjøredager = listOf(onsdagFørPåske, skjærtorsdag, langfredag, andrePåskedag, tirsdagEtterPåske, onsdagEtterPåske)
        ferdigeTasker.add(lagFerdigTask(fom = LocalDate.of(2026, 3, 30), tom = tirsdagFørPåske))

        // Act
        kjøredager.forEach { kjøredag -> kjørScheduler(dagensDato = kjøredag, opprettetTaskBlirFerdig = true) }

        // Assert
        assertThat(opprettedePerioder()).containsExactly(
            tirsdagFørPåske to onsdagFørPåske,
            onsdagFørPåske to skjærtorsdag,
            skjærtorsdag to langfredag,
            langfredag to andrePåskedag,
            andrePåskedag to tirsdagEtterPåske,
            tirsdagEtterPåske to onsdagEtterPåske,
        )
    }

    @Test
    fun `skal ta med dagen som mangler når gårsdagens task ikke ble ferdig`() {
        // Arrange
        val mandag = LocalDate.of(2026, 3, 23)
        val onsdag = LocalDate.of(2026, 3, 25)
        ferdigeTasker.add(lagFerdigTask(fom = LocalDate.of(2026, 3, 20), tom = mandag))

        // Act
        kjørScheduler(onsdag)

        // Assert
        assertThat(opprettedePerioder()).containsExactly(mandag to onsdag)
    }

    @Test
    fun `skal ikke opprette task når forrige periode slutter i dag`() {
        // Arrange
        val onsdag = LocalDate.of(2026, 3, 25)
        ferdigeTasker.add(lagFerdigTask(fom = LocalDate.of(2026, 3, 24), tom = onsdag))

        // Act
        kjørScheduler(onsdag)

        // Assert
        assertThat(opprettedeTasker).isEmpty()
    }

    @Test
    fun `skal ikke opprette task når forrige periode slutter etter dagens dato`() {
        // Arrange
        val onsdag = LocalDate.of(2026, 3, 25)
        ferdigeTasker.add(lagFerdigTask(fom = LocalDate.of(2026, 3, 30), tom = LocalDate.of(2026, 3, 31)))

        // Act
        kjørScheduler(onsdag)

        // Assert
        assertThat(opprettedeTasker).isEmpty()
    }

    private fun kjørScheduler(
        dagensDato: LocalDate,
        opprettetTaskBlirFerdig: Boolean = false,
    ) {
        every { taskService.save(any()) } answers {
            val task = firstArg<Task>().copy(opprettetTid = dagensDato.atTime(8, 0))
            opprettedeTasker.add(task)
            if (opprettetTaskBlirFerdig) ferdigeTasker.add(task)
            task
        }

        GrensesnittavstemmingScheduler(
            taskService = taskService,
            envService = envService,
            clockProvider = TestClockProvider.lagClockProviderMedFastTidspunkt(dagensDato),
        ).utfør()
    }

    private fun opprettedePerioder(): List<Pair<LocalDate, LocalDate>> =
        opprettedeTasker
            .map { jsonMapper.readValue(it.payload, GrensesnittavstemmingTaskDto::class.java) }
            .map { it.fom.toLocalDate() to it.tom.toLocalDate() }

    private fun lagFerdigTask(
        fom: LocalDate,
        tom: LocalDate,
    ) = Task(
        type = GrensesnittavstemmingTask.TASK_STEP_TYPE,
        payload = jsonMapper.writeValueAsString(GrensesnittavstemmingTaskDto(fom.atStartOfDay(), tom.atStartOfDay(), UUID.randomUUID())),
    ).copy(opprettetTid = tom.atTime(8, 0))
}
