package no.nav.familie.ks.sak.kjerne.brev.mottaker

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder
import no.nav.familie.ks.sak.common.exception.FunksjonellFeil
import no.nav.familie.ks.sak.datagenerator.lagBrevmottakerDb
import no.nav.familie.ks.sak.kjerne.logg.LoggService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class BrevmottakerOppretterTest {
    private val brevmottakerRepository = mockk<BrevmottakerRepository>()
    private val validerBrevmottakerService = mockk<ValiderBrevmottakerService>()
    private val loggService = mockk<LoggService>()
    private val brevmottakerOppretter =
        BrevmottakerOppretter(
            brevmottakerRepository = brevmottakerRepository,
            loggService = loggService,
            validerBrevmottakerService = validerBrevmottakerService,
        )

    @Test
    fun `skal validere, logge og lagre brevmottaker`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDb(behandlingId = 200)
        val lagretBrevmottaker = brevmottaker.copy(id = 1)

        every {
            validerBrevmottakerService.validerAtBehandlingIkkeInneholderStrengtFortroligePersonerMedManuelleBrevmottakere(
                behandlingId = 200,
                nyBrevmottaker = brevmottaker,
                ekstraBarnLagtTilIBrev = emptyList(),
            )
        } just runs
        every { brevmottakerRepository.finnBrevmottakerePåBehandling(200) } returns emptyList()
        every { loggService.opprettBrevmottakerLogg(brevmottaker, false) } just runs
        every { brevmottakerRepository.save(brevmottaker) } returns lagretBrevmottaker

        // Act
        val resultat = brevmottakerOppretter.opprettBrevmottaker(brevmottaker)

        // Assert
        assertThat(resultat).isSameAs(lagretBrevmottaker)
        verifyOrder {
            validerBrevmottakerService.validerAtBehandlingIkkeInneholderStrengtFortroligePersonerMedManuelleBrevmottakere(
                behandlingId = 200,
                nyBrevmottaker = brevmottaker,
                ekstraBarnLagtTilIBrev = emptyList(),
            )
            loggService.opprettBrevmottakerLogg(brevmottaker, false)
            brevmottakerRepository.save(brevmottaker)
        }
    }

    @Test
    fun `skal verken opprette historikk eller lagre når adressebeskyttelseskontrollen avviser mottakeren`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDb()

        every {
            validerBrevmottakerService.validerAtBehandlingIkkeInneholderStrengtFortroligePersonerMedManuelleBrevmottakere(any(), any(), any())
        } throws FunksjonellFeil("Ugyldig brevmottaker")

        // Act & Assert
        assertThatThrownBy { brevmottakerOppretter.opprettBrevmottaker(brevmottaker) }
            .isInstanceOf(FunksjonellFeil::class.java)
            .hasMessage("Ugyldig brevmottaker")

        verify(exactly = 0) { loggService.opprettBrevmottakerLogg(any(), any()) }
        verify(exactly = 0) { brevmottakerRepository.save(any()) }
    }

    @Test
    fun `skal avvise navn på 81 tegn uten historikk eller lagring`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDb(navn = "N".repeat(81))
        tillatAdressebeskyttelseskontroll()

        // Act & Assert
        assertThatThrownBy { brevmottakerOppretter.opprettBrevmottaker(brevmottaker) }
            .isInstanceOf(FunksjonellFeil::class.java)
            .hasMessageContaining("80 tegn")
        verify(exactly = 0) { loggService.opprettBrevmottakerLogg(any(), any()) }
        verify(exactly = 0) { brevmottakerRepository.save(any()) }
    }

    @Test
    fun `skal avvise fullmektig når en fullmektig allerede er lagret uten ny historikk eller lagring`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDb(behandlingId = 200)
        tillatAdressebeskyttelseskontroll()
        every { brevmottakerRepository.finnBrevmottakerePåBehandling(200) } returns listOf(lagBrevmottakerDb(behandlingId = 200))

        // Act & Assert
        assertThatThrownBy { brevmottakerOppretter.opprettBrevmottaker(brevmottaker) }
            .isInstanceOf(FunksjonellFeil::class.java)
            .hasMessageContaining("Samme mottakertype")
        verify(exactly = 0) { loggService.opprettBrevmottakerLogg(any(), any()) }
        verify(exactly = 0) { brevmottakerRepository.save(any()) }
    }

    @Test
    fun `skal godta utenlandsbruker sammen med verge uten å validere eldre mottakerfelt på nytt`() {
        // Arrange
        val eksisterendeMottaker = lagBrevmottakerDb(behandlingId = 200, type = MottakerType.VERGE, navn = "")
        val nyMottaker =
            lagBrevmottakerDb(
                behandlingId = 200,
                type = MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE,
                landkode = "SE",
                postnummer = "",
                poststed = "",
            )
        val lagretMottaker = nyMottaker.copy(id = 2)
        tillatAdressebeskyttelseskontroll()
        every { brevmottakerRepository.finnBrevmottakerePåBehandling(200) } returns listOf(eksisterendeMottaker)
        every { loggService.opprettBrevmottakerLogg(nyMottaker, false) } just runs
        every { brevmottakerRepository.save(nyMottaker) } returns lagretMottaker

        // Act
        val resultat = brevmottakerOppretter.opprettBrevmottaker(nyMottaker)

        // Assert
        assertThat(resultat).isSameAs(lagretMottaker)
        verify(exactly = 1) { loggService.opprettBrevmottakerLogg(nyMottaker, false) }
        verify(exactly = 1) { brevmottakerRepository.save(nyMottaker) }
    }

    @Test
    fun `skal avvise blanktegn i obligatoriske mottakerfelt uten historikk eller lagring`() {
        // Arrange
        val brevmottakere =
            listOf(
                lagBrevmottakerDb(behandlingId = 200, navn = " "),
                lagBrevmottakerDb(behandlingId = 200, adresselinje1 = " "),
                lagBrevmottakerDb(behandlingId = 200, postnummer = " "),
                lagBrevmottakerDb(behandlingId = 200, poststed = " "),
            )
        tillatAdressebeskyttelseskontroll()

        // Act & Assert
        brevmottakere.forEach { brevmottaker ->
            assertThatThrownBy { brevmottakerOppretter.opprettBrevmottaker(brevmottaker) }
                .isInstanceOf(FunksjonellFeil::class.java)
        }
        verify(exactly = 0) { loggService.opprettBrevmottakerLogg(any(), any()) }
        verify(exactly = 0) { brevmottakerRepository.save(any()) }
    }

    private fun tillatAdressebeskyttelseskontroll() {
        every {
            validerBrevmottakerService.validerAtBehandlingIkkeInneholderStrengtFortroligePersonerMedManuelleBrevmottakere(any(), any(), any())
        } just runs
    }
}
