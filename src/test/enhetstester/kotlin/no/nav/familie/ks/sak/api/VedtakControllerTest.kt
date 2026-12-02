package no.nav.familie.ks.sak.api

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import no.nav.familie.kontrakter.felles.Ressurs
import no.nav.familie.ks.sak.data.lagBehandling
import no.nav.familie.ks.sak.data.lagVedtak
import no.nav.familie.ks.sak.kjerne.behandling.steg.vedtak.VedtakService
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class VedtakControllerTest {
    private val vedtakService = mockk<VedtakService>()
    private val tilgangService = mockk<TilgangService>()
    private val vedtakController =
        VedtakController(
            vedtakService = vedtakService,
            tilgangService = tilgangService,
        )

    private val behandling = lagBehandling()
    private val vedtak = lagVedtak(behandling = behandling, vedtaksDato = LocalDateTime.of(2026, 1, 1, 10, 0))

    @BeforeEach
    fun setUp() {
        justRun { tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(any(), any(), any(), any()) }
    }

    @Nested
    inner class HentVedtakPåBehandling {
        @Test
        fun `skal returnere aktivt vedtak på behandlingen`() {
            // Arrange
            every { vedtakService.finnAktivtVedtakForBehandling(behandlingId = behandling.id) } returns vedtak

            // Act
            val respons = vedtakController.hentVedtakPåBehandling(behandling.id)

            // Assert
            assertThat(respons.body?.data?.id).isEqualTo(vedtak.id)
            assertThat(respons.body?.data?.vedtaksdato).isEqualTo(vedtak.vedtaksdato)
        }

        @Test
        fun `skal returnere null når behandlingen ikke har aktivt vedtak`() {
            // Arrange
            every { vedtakService.finnAktivtVedtakForBehandling(behandlingId = behandling.id) } returns null

            // Act
            val respons = vedtakController.hentVedtakPåBehandling(behandling.id)

            // Assert
            assertThat(respons.body?.status).isEqualTo(Ressurs.Status.SUKSESS)
            assertThat(respons.body?.data).isNull()
        }
    }
}
