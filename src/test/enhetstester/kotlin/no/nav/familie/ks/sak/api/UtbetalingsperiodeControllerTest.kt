package no.nav.familie.ks.sak.api

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import no.nav.familie.ks.sak.datagenerator.lagUtbetalingsperiodeResponsDto
import no.nav.familie.ks.sak.kjerne.behandling.BehandlingService
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class UtbetalingsperiodeControllerTest {
    private val behandlingService = mockk<BehandlingService>()
    private val tilgangService = mockk<TilgangService>()
    private val utbetalingsperiodeController =
        UtbetalingsperiodeController(
            behandlingService = behandlingService,
            tilgangService = tilgangService,
        )

    private val behandlingId = 1L

    @BeforeEach
    fun setUp() {
        justRun { tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(any(), any(), any(), any()) }
    }

    @Nested
    inner class HentUtbetalingsperioder {
        @Test
        fun `skal returnere utbetalingsperiodene på behandlingen`() {
            // Arrange
            val utbetalingsperioder = listOf(lagUtbetalingsperiodeResponsDto())
            every { behandlingService.hentUtbetalingsperioder(behandlingId) } returns utbetalingsperioder

            // Act
            val respons = utbetalingsperiodeController.hentUtbetalingsperioder(behandlingId)

            // Assert
            assertThat(respons.body?.data).isEqualTo(utbetalingsperioder)
        }
    }
}
