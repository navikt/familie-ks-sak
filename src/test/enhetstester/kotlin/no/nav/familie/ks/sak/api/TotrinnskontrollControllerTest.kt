package no.nav.familie.ks.sak.api

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import no.nav.familie.kontrakter.felles.Ressurs
import no.nav.familie.ks.sak.config.BehandlerRolle
import no.nav.familie.ks.sak.data.lagBehandling
import no.nav.familie.ks.sak.data.lagToTrinnskontroll
import no.nav.familie.ks.sak.kjerne.totrinnskontroll.TotrinnskontrollService
import no.nav.familie.ks.sak.sikkerhet.AuditLoggerEvent
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class TotrinnskontrollControllerTest {
    private val tilgangService = mockk<TilgangService>()
    private val totrinnskontrollService = mockk<TotrinnskontrollService>()
    private val totrinnskontrollController =
        TotrinnskontrollController(
            tilgangService = tilgangService,
            totrinnskontrollService = totrinnskontrollService,
        )

    private val behandling = lagBehandling()
    private val totrinnskontroll = lagToTrinnskontroll(behandling = behandling, godkjent = false)

    @BeforeEach
    fun setUp() {
        justRun { tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(any(), any(), any(), any()) }
    }

    @Nested
    inner class HentTotrinnskontrollPåBehandling {
        @Test
        fun `skal returnere totrinnskontrollen på behandlingen`() {
            // Arrange
            every { totrinnskontrollService.finnAktivForBehandling(behandlingId = behandling.id) } returns totrinnskontroll

            // Act
            val respons = totrinnskontrollController.hentTotrinnskontrollPåBehandling(behandling.id)

            // Assert
            val totrinnskontrollDto = respons.body?.data
            assertThat(totrinnskontrollDto?.saksbehandler).isEqualTo(totrinnskontroll.saksbehandler)
            assertThat(totrinnskontrollDto?.saksbehandlerId).isEqualTo(totrinnskontroll.saksbehandlerId)
            assertThat(totrinnskontrollDto?.beslutter).isEqualTo(totrinnskontroll.beslutter)
            assertThat(totrinnskontrollDto?.godkjent).isFalse()
        }

        @Test
        fun `skal returnere null når behandlingen ikke har totrinnskontroll`() {
            // Arrange
            every { totrinnskontrollService.finnAktivForBehandling(behandlingId = behandling.id) } returns null

            // Act
            val respons = totrinnskontrollController.hentTotrinnskontrollPåBehandling(behandling.id)

            // Assert
            assertThat(respons.body?.status).isEqualTo(Ressurs.Status.SUKSESS)
            assertThat(respons.body?.data).isNull()
        }

        @Test
        fun `skal kreve veilederrolle og tilgang til behandlingen`() {
            // Arrange
            every { totrinnskontrollService.finnAktivForBehandling(behandlingId = behandling.id) } returns null

            // Act
            totrinnskontrollController.hentTotrinnskontrollPåBehandling(behandling.id)

            // Assert
            verify(exactly = 1) {
                tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(
                    behandlingId = behandling.id,
                    event = AuditLoggerEvent.ACCESS,
                    minimumBehandlerRolle = BehandlerRolle.VEILEDER,
                    handling = "hente totrinnskontroll",
                )
            }
        }
    }
}
