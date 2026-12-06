package no.nav.familie.ks.sak.kjerne.adopsjon

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import no.nav.familie.ks.sak.data.randomAktør
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AdopsjonServiceTest {
    private val adopsjonRepository = mockk<AdopsjonRepository>()
    private val adopsjonService = AdopsjonService(adopsjonRepository)

    @Test
    fun `Skal lagre adopsjonsdato hvis det ikke finnes fra før`() {
        // Arrange
        val behandlingId = 1.toLong()
        val barnAktør = randomAktør()
        val adopsjonsdato = LocalDate.now().minusYears(1)

        every { adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, any()) } returns null

        val nyAdopsjonSlot = slot<Adopsjon>()
        every { adopsjonRepository.saveAndFlush(capture(nyAdopsjonSlot)) } returns mockk()

        // Act
        adopsjonService.oppdaterAdopsjonsdato(behandlingId, aktør = barnAktør, nyAdopsjonsdato = adopsjonsdato)

        // Assert
        verify(exactly = 0) { adopsjonRepository.delete(any()) }
        verify(exactly = 1) { adopsjonRepository.saveAndFlush(any()) }

        val lagretAdopsjon = nyAdopsjonSlot.captured
        assertThat(lagretAdopsjon.behandlingId).isEqualTo(behandlingId)
        assertThat(lagretAdopsjon.aktør).isEqualTo(barnAktør)
        assertThat(lagretAdopsjon.adopsjonsdato).isEqualTo(adopsjonsdato)
    }

    @Test
    fun `Skal slette gammel adopsjonsdato og lagre ny`() {
        // Arrange
        val behandlingId = 1.toLong()
        val barnAktør = randomAktør()
        val gammelAdopsjon = Adopsjon(behandlingId = behandlingId, aktør = barnAktør, adopsjonsdato = LocalDate.now().minusYears(2))
        val nyAdopsjonsdato = LocalDate.now().minusYears(1)

        every { adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, any()) } returns gammelAdopsjon

        val gammelAdopsjonSlot = slot<Adopsjon>()
        val nyAdopsjonSlot = slot<Adopsjon>()
        every { adopsjonRepository.delete(capture(gammelAdopsjonSlot)) } returns mockk()
        every { adopsjonRepository.flush() } returns mockk()
        every { adopsjonRepository.saveAndFlush(capture(nyAdopsjonSlot)) } returns mockk()

        // Act
        adopsjonService.oppdaterAdopsjonsdato(behandlingId, aktør = barnAktør, nyAdopsjonsdato = nyAdopsjonsdato)

        // Assert
        verify(exactly = 1) { adopsjonRepository.delete(gammelAdopsjon) }
        verify(exactly = 1) { adopsjonRepository.saveAndFlush(any()) }

        val lagretAdopsjon = nyAdopsjonSlot.captured
        assertThat(lagretAdopsjon.behandlingId).isEqualTo(behandlingId)
        assertThat(lagretAdopsjon.aktør).isEqualTo(barnAktør)
        assertThat(lagretAdopsjon.adopsjonsdato).isEqualTo(nyAdopsjonsdato)
    }

    @Test
    fun `Skal slette gammel adopsjonsdato hvis ny adopsjonsdato er null`() {
        // Arrange
        val behandlingId = 1.toLong()
        val barnAktør = randomAktør()
        val gammelAdopsjon = Adopsjon(behandlingId = behandlingId, aktør = barnAktør, adopsjonsdato = LocalDate.now().minusYears(2))

        every { adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, any()) } returns gammelAdopsjon

        val gammelAdopsjonSlot = slot<Adopsjon>()
        every { adopsjonRepository.delete(capture(gammelAdopsjonSlot)) } returns mockk()
        every { adopsjonRepository.flush() } returns mockk()

        // Act
        adopsjonService.oppdaterAdopsjonsdato(behandlingId, aktør = barnAktør, nyAdopsjonsdato = null)

        // Assert
        verify(exactly = 1) { adopsjonRepository.delete(gammelAdopsjon) }
        verify(exactly = 0) { adopsjonRepository.saveAndFlush(any()) }
    }

    @Test
    fun `Skal ikke gjøre noen ting hvis ny adopsjonsdato er lik eksisterende`() {
        // Arrange
        val behandlingId = 1.toLong()
        val barnAktør = randomAktør()
        val adopsjonsdato = LocalDate.now().minusYears(1)
        val gammelAdopsjon = Adopsjon(behandlingId = behandlingId, aktør = barnAktør, adopsjonsdato = adopsjonsdato)

        every { adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, any()) } returns gammelAdopsjon

        // Act
        adopsjonService.oppdaterAdopsjonsdato(behandlingId, aktør = barnAktør, nyAdopsjonsdato = adopsjonsdato)

        // Assert
        verify(exactly = 0) { adopsjonRepository.delete(any()) }
        verify(exactly = 0) { adopsjonRepository.saveAndFlush(any()) }
    }

    @Test
    fun `Skal ikke gjøre noen ting hvis det verken finnes eksisterende eller ny adopsjonsdato`() {
        // Arrange
        val behandlingId = 1.toLong()
        val barnAktør = randomAktør()

        every { adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, any()) } returns null

        // Act
        adopsjonService.oppdaterAdopsjonsdato(behandlingId, aktør = barnAktør, nyAdopsjonsdato = null)

        // Assert
        verify(exactly = 0) { adopsjonRepository.delete(any()) }
        verify(exactly = 0) { adopsjonRepository.saveAndFlush(any()) }
    }

    @Test
    fun `Skal kopiere adopsjoner fra forrige behandling`() {
        // Arrange
        val forrigeBehandlingId = 1.toLong()
        val behandlingId = 2.toLong()
        val barn1Aktør = randomAktør()
        val barn2Aktør = randomAktør()

        val adopsjonsdatoBarn1 = LocalDate.now().minusMonths(8)
        val adopsjonsdatoBarn2 = LocalDate.now().minusMonths(11)

        val adopsjonerForrigeBehandling =
            listOf(
                Adopsjon(behandlingId = forrigeBehandlingId, aktør = barn1Aktør, adopsjonsdato = adopsjonsdatoBarn1),
                Adopsjon(behandlingId = forrigeBehandlingId, aktør = barn2Aktør, adopsjonsdato = adopsjonsdatoBarn2),
            )

        every { adopsjonRepository.hentAlleAdopsjonerForBehandling(forrigeBehandlingId) } returns adopsjonerForrigeBehandling

        val nyeAdopsjoner = mutableListOf<Adopsjon>()
        every { adopsjonRepository.save(capture(nyeAdopsjoner)) } returns mockk()

        // Act
        adopsjonService.kopierAdopsjonerFraForrigeBehandling(behandlingId = behandlingId, forrigeBehandlingId = forrigeBehandlingId)

        // Assert
        verify(exactly = 2) { adopsjonRepository.save(any()) }

        assertThat(nyeAdopsjoner).hasSize(2)

        assertThat(nyeAdopsjoner[0].behandlingId).isEqualTo(behandlingId)
        assertThat(nyeAdopsjoner[0].aktør).isEqualTo(barn1Aktør)
        assertThat(nyeAdopsjoner[0].adopsjonsdato).isEqualTo(adopsjonsdatoBarn1)

        assertThat(nyeAdopsjoner[1].behandlingId).isEqualTo(behandlingId)
        assertThat(nyeAdopsjoner[1].aktør).isEqualTo(barn2Aktør)
        assertThat(nyeAdopsjoner[1].adopsjonsdato).isEqualTo(adopsjonsdatoBarn2)
    }
}
