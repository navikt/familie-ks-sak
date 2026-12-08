package no.nav.familie.ks.sak.no.nav.familie.ks.sak.kjerne.vedtak.refusjonEøs

import no.nav.familie.ks.sak.OppslagSpringRunnerTest
import no.nav.familie.ks.sak.api.dto.RefusjonEøsDto
import no.nav.familie.ks.sak.common.exception.Feil
import no.nav.familie.ks.sak.kjerne.behandling.BehandlingService
import no.nav.familie.ks.sak.kjerne.behandling.steg.vedtak.refusjonEøs.RefusjonEøsService
import no.nav.familie.ks.sak.kjerne.fagsak.domene.FagsakStatus
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import java.time.Month

class RefusjonEøsServiceTest(
    @param:Autowired val refusjonEøsService: RefusjonEøsService,
    @param:Autowired val behandlingService: BehandlingService,
) : OppslagSpringRunnerTest() {
    @BeforeEach
    fun beforeEach() {
        opprettSøkerFagsakOgBehandling(fagsakStatus = FagsakStatus.LØPENDE)
    }

    @Test
    fun kanLagreEndreOgSlette() {
        // Arrange
        val refusjonEøs =
            RefusjonEøsDto(
                id = 0,
                fom = LocalDate.of(2020, Month.JANUARY, 1),
                tom = LocalDate.of(2021, Month.MAY, 31),
                refusjonsbeløp = 1234,
                land = "SE",
                refusjonAvklart = true,
            )

        // Act
        val id = refusjonEøsService.leggTilRefusjonEøsPeriode(refusjonEøs = refusjonEøs, behandlingId = behandling.id)

        // Assert
        refusjonEøsService
            .hentRefusjonEøsPerioder(behandlingId = behandling.id)
            .also { Assertions.assertThat(it[0].id).isEqualTo(id) }
            .also { Assertions.assertThat(it[0].fom).isEqualTo("2020-01-01") }
            .also { Assertions.assertThat(it[0].tom).isEqualTo("2021-05-31") }

        // Act
        refusjonEøsService.oppdaterRefusjonEøsPeriode(
            refusjonEøs =
                RefusjonEøsDto(
                    id = id,
                    fom = LocalDate.of(2020, Month.JANUARY, 1),
                    tom = LocalDate.of(2020, Month.MAY, 31),
                    refusjonsbeløp = 1,
                    land = "NL",
                    refusjonAvklart = false,
                ),
            id = id,
            behandlingId = behandling.id,
        )

        // Assert
        refusjonEøsService
            .hentRefusjonEøsPerioder(behandlingId = behandling.id)
            .also { Assertions.assertThat(it[0].id).isEqualTo(id) }
            .also { Assertions.assertThat(it[0].tom).isEqualTo("2020-05-31") }
            .also { Assertions.assertThat(it[0].refusjonsbeløp).isEqualTo(1) }
            .also { Assertions.assertThat(it[0].land).isEqualTo("NL") }
            .also { Assertions.assertThat(it[0].refusjonAvklart).isEqualTo(false) }

        // Arrange
        val refusjonEøs2 =
            RefusjonEøsDto(
                id = 0,
                fom = LocalDate.of(2019, Month.DECEMBER, 1),
                tom = LocalDate.of(2019, Month.DECEMBER, 31),
                refusjonsbeløp = 100,
                land = "DK",
                refusjonAvklart = false,
            )

        // Act
        val id2 = refusjonEøsService.leggTilRefusjonEøsPeriode(refusjonEøs = refusjonEøs2, behandlingId = behandling.id)

        // Assert
        refusjonEøsService
            .hentRefusjonEøsPerioder(behandlingId = behandling.id)
            .also { Assertions.assertThat(it.size).isEqualTo(2) }
            .also { Assertions.assertThat(it[0].id).isEqualTo(id2) }

        // Act
        refusjonEøsService.fjernRefusjonEøsPeriode(id = id, behandlingId = behandling.id)

        // Assert
        refusjonEøsService
            .hentRefusjonEøsPerioder(behandlingId = behandling.id)
            .also { Assertions.assertThat(it.size).isEqualTo(1) }
            .also { Assertions.assertThat(it[0].id).isEqualTo(id2) }
    }

    @Test
    fun `skal kaste feil og ikke endre eller slette når perioden tilhører en annen behandling`() {
        // Arrange
        val refusjonEøs =
            RefusjonEøsDto(
                id = 0,
                fom = LocalDate.of(2020, Month.JANUARY, 1),
                tom = LocalDate.of(2021, Month.MAY, 31),
                refusjonsbeløp = 1234,
                land = "SE",
                refusjonAvklart = true,
            )
        val id = refusjonEøsService.leggTilRefusjonEøsPeriode(refusjonEøs = refusjonEøs, behandlingId = behandling.id)
        val annenBehandlingId = behandling.id + 1

        // Act & Assert
        assertThrows<Feil> {
            refusjonEøsService.oppdaterRefusjonEøsPeriode(refusjonEøs = refusjonEøs.copy(refusjonsbeløp = 1), id = id, behandlingId = annenBehandlingId)
        }
        assertThrows<Feil> {
            refusjonEøsService.fjernRefusjonEøsPeriode(id = id, behandlingId = annenBehandlingId)
        }

        refusjonEøsService
            .hentRefusjonEøsPerioder(behandlingId = behandling.id)
            .also { Assertions.assertThat(it.single().refusjonsbeløp).isEqualTo(1234) }
    }
}
