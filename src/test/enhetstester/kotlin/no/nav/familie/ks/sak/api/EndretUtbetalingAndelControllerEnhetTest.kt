package no.nav.familie.ks.sak.api

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import no.nav.familie.kontrakter.felles.Ressurs
import no.nav.familie.ks.sak.common.exception.RolleTilgangskontrollFeil
import no.nav.familie.ks.sak.config.BehandlerRolle
import no.nav.familie.ks.sak.data.lagAndelTilkjentYtelse
import no.nav.familie.ks.sak.data.lagBehandling
import no.nav.familie.ks.sak.data.lagEndretUtbetalingAndelMedAndelerTilkjentYtelse
import no.nav.familie.ks.sak.data.randomAktør
import no.nav.familie.ks.sak.kjerne.beregning.AndelerTilkjentYtelseOgEndreteUtbetalingerService
import no.nav.familie.ks.sak.kjerne.endretutbetaling.domene.Årsak
import no.nav.familie.ks.sak.sikkerhet.AuditLoggerEvent
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.time.YearMonth

class EndretUtbetalingAndelControllerEnhetTest {
    private val tilgangService = mockk<TilgangService>()
    private val andelerTilkjentYtelseOgEndreteUtbetalingerService = mockk<AndelerTilkjentYtelseOgEndreteUtbetalingerService>()
    private val endretUtbetalingAndelController =
        EndretUtbetalingAndelController(
            endretUtbetalingAndelService = mockk(),
            tilgangService = tilgangService,
            behandlingService = mockk(),
            tilbakestillBehandlingService = mockk(),
            andelerTilkjentYtelseOgEndreteUtbetalingerService = andelerTilkjentYtelseOgEndreteUtbetalingerService,
        )

    private val behandling = lagBehandling()

    @BeforeEach
    fun setUp() {
        justRun { tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(any(), any(), any(), any()) }
    }

    @Nested
    inner class HentEndretUtbetalingAndelerPåBehandling {
        @Test
        fun `skal returnere endrede utbetalinger for behandling`() {
            // Arrange
            val barn = randomAktør()
            every { andelerTilkjentYtelseOgEndreteUtbetalingerService.finnEndreteUtbetalingerMedAndelerTilkjentYtelse(behandling.id) } returns
                listOf(
                    lagEndretUtbetalingAndelMedAndelerTilkjentYtelse(
                        id = 1,
                        behandlingId = behandling.id,
                        aktører = setOf(barn),
                        prosent = BigDecimal.ZERO,
                        fom = YearMonth.of(2024, 8),
                        tom = YearMonth.of(2024, 8),
                        årsak = Årsak.FULLTIDSPLASS_I_BARNEHAGE_AUGUST_2024,
                        andelTilkjentYtelser =
                            mutableListOf(
                                lagAndelTilkjentYtelse(
                                    behandling = behandling,
                                    aktør = barn,
                                    stønadFom = YearMonth.of(2024, 8),
                                    stønadTom = YearMonth.of(2024, 8),
                                ),
                            ),
                    ),
                )

            // Act
            val respons = endretUtbetalingAndelController.hentEndretUtbetalingAndelerPåBehandling(behandling.id)

            // Assert
            assertThat(respons.body?.status).isEqualTo(Ressurs.Status.SUKSESS)
            val endretUtbetalingAndel = respons.body?.data?.single()
            assertThat(endretUtbetalingAndel?.id).isEqualTo(1L)
            assertThat(endretUtbetalingAndel?.personIdenter).containsExactly(barn.aktivFødselsnummer())
            assertThat(endretUtbetalingAndel?.prosent).isEqualTo(BigDecimal.ZERO)
            assertThat(endretUtbetalingAndel?.fom).isEqualTo(YearMonth.of(2024, 8))
            assertThat(endretUtbetalingAndel?.tom).isEqualTo(YearMonth.of(2024, 8))
            assertThat(endretUtbetalingAndel?.årsak).isEqualTo(Årsak.FULLTIDSPLASS_I_BARNEHAGE_AUGUST_2024)
            assertThat(endretUtbetalingAndel?.erTilknyttetAndeler).isTrue()
        }

        @Test
        fun `skal returnere tom liste når behandlingen ikke har endrede utbetalinger`() {
            // Arrange
            every { andelerTilkjentYtelseOgEndreteUtbetalingerService.finnEndreteUtbetalingerMedAndelerTilkjentYtelse(behandling.id) } returns emptyList()

            // Act
            val respons = endretUtbetalingAndelController.hentEndretUtbetalingAndelerPåBehandling(behandling.id)

            // Assert
            assertThat(respons.body?.status).isEqualTo(Ressurs.Status.SUKSESS)
            assertThat(respons.body?.data).isEmpty()
        }

        @Test
        fun `skal kreve veilederrolle og tilgang til behandlingen`() {
            // Arrange
            every { andelerTilkjentYtelseOgEndreteUtbetalingerService.finnEndreteUtbetalingerMedAndelerTilkjentYtelse(behandling.id) } returns emptyList()

            // Act
            endretUtbetalingAndelController.hentEndretUtbetalingAndelerPåBehandling(behandling.id)

            // Assert
            verify(exactly = 1) {
                tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(
                    behandlingId = behandling.id,
                    event = AuditLoggerEvent.ACCESS,
                    minimumBehandlerRolle = BehandlerRolle.VEILEDER,
                    handling = "hente endrede utbetalingsperioder",
                )
            }
        }

        @Test
        fun `skal ikke hente endrede utbetalinger når saksbehandler mangler tilgang`() {
            // Arrange
            every {
                tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(behandling.id, AuditLoggerEvent.ACCESS, BehandlerRolle.VEILEDER, any())
            } throws RolleTilgangskontrollFeil("Mangler tilgang til fagsaken")

            // Act & Assert
            assertThrows<RolleTilgangskontrollFeil> {
                endretUtbetalingAndelController.hentEndretUtbetalingAndelerPåBehandling(behandling.id)
            }

            verify(exactly = 0) { andelerTilkjentYtelseOgEndreteUtbetalingerService.finnEndreteUtbetalingerMedAndelerTilkjentYtelse(any()) }
        }
    }
}
