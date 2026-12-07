package no.nav.familie.ks.sak.kjerne.eøs.valutakurs

import no.nav.familie.ks.sak.OppslagSpringRunnerTest
import no.nav.familie.ks.sak.data.lagBehandling
import no.nav.familie.ks.sak.data.lagValutakurs
import no.nav.familie.ks.sak.data.randomAktør
import no.nav.familie.ks.sak.kjerne.behandling.domene.BehandlingRepository
import no.nav.familie.ks.sak.kjerne.fagsak.domene.Fagsak
import no.nav.familie.ks.sak.kjerne.fagsak.domene.FagsakRepository
import no.nav.familie.ks.sak.kjerne.personident.AktørRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class ValutakursRepositoryTest(
    @param:Autowired private val aktørIdRepository: AktørRepository,
    @param:Autowired private val fagsakRepository: FagsakRepository,
    @param:Autowired private val behandlingRepository: BehandlingRepository,
    @param:Autowired private val valutakursRepository: ValutakursRepository,
) : OppslagSpringRunnerTest() {
    @Test
    fun `Skal lagre flere valutakurser med gjenbruk av flere aktører`() {
        // Arrange
        val søker = aktørIdRepository.save(randomAktør())
        val barn1 = aktørIdRepository.save(randomAktør())
        val barn2 = aktørIdRepository.save(randomAktør())

        val fagsak = fagsakRepository.save(Fagsak(aktør = søker))
        val behandling = behandlingRepository.save(lagBehandling(fagsak))

        // Act
        val valutakurs =
            valutakursRepository.save(
                lagValutakurs(
                    barnAktører = setOf(barn1, barn2),
                ).also { it.behandlingId = behandling.id },
            )

        val valutakurs2 =
            valutakursRepository.save(
                lagValutakurs(
                    barnAktører = setOf(barn1, barn2),
                ).also { it.behandlingId = behandling.id },
            )

        // Assert
        assertEquals(valutakurs.barnAktører, valutakurs2.barnAktører)
    }

    @Test
    fun `Skal lagre skjema-feltene`() {
        // Arrange
        val søker = aktørIdRepository.save(randomAktør())
        val barn1 = aktørIdRepository.save(randomAktør())

        val fagsak = fagsakRepository.save(Fagsak(aktør = søker))
        val behandling = behandlingRepository.save(lagBehandling(fagsak))

        val valutakurs =
            valutakursRepository.save(
                lagValutakurs(
                    behandlingId = behandling.id,
                    barnAktører = setOf(barn1),
                    fom = YearMonth.of(2020, 1),
                    tom = YearMonth.of(2021, 12),
                    valutakode = "EUR",
                    valutakursdato = LocalDate.of(2020, 2, 17),
                    kurs = BigDecimal.valueOf(10.453),
                ),
            )

        // Act
        val hentedeValutakurser =
            valutakursRepository.findByBehandlingId(behandlingId = behandling.id)

        // Assert
        assertEquals(1, hentedeValutakurser.size)
        assertEquals(valutakurs, hentedeValutakurser.first())
    }
}
