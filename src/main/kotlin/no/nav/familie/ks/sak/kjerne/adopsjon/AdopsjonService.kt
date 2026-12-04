package no.nav.familie.ks.sak.kjerne.adopsjon

import jakarta.transaction.Transactional
import no.nav.familie.ks.sak.kjerne.personident.Aktør
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class AdopsjonService(
    private val adopsjonRepository: AdopsjonRepository,
) {
    fun hentAlleAdopsjonerForBehandling(behandlingId: Long): List<Adopsjon> = adopsjonRepository.hentAlleAdopsjonerForBehandling(behandlingId)

    fun finnAdopsjonForAktørIBehandling(
        aktør: Aktør,
        behandlingId: Long,
    ): Adopsjon? = adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId, aktør)

    @Transactional
    fun oppdaterAdopsjonsdato(
        behandlingId: Long,
        aktør: Aktør,
        nyAdopsjonsdato: LocalDate?,
    ) {
        val nåværendeAdopsjon = adopsjonRepository.finnAdopsjonForAktørIBehandling(behandlingId = behandlingId, aktør = aktør)

        if (nåværendeAdopsjon?.adopsjonsdato == nyAdopsjonsdato) {
            return
        }

        if (nåværendeAdopsjon != null) {
            adopsjonRepository.delete(nåværendeAdopsjon)
            adopsjonRepository.flush()
        }
        if (nyAdopsjonsdato != null) {
            adopsjonRepository.saveAndFlush(Adopsjon(behandlingId = behandlingId, aktør = aktør, adopsjonsdato = nyAdopsjonsdato))
        }
    }

    @Transactional
    fun kopierAdopsjonerFraForrigeBehandling(
        behandlingId: Long,
        forrigeBehandlingId: Long,
    ) {
        val adopsjonerForrigeBehandling = hentAlleAdopsjonerForBehandling(forrigeBehandlingId)

        adopsjonerForrigeBehandling.forEach { adopsjon ->
            val nyAdopsjon = Adopsjon(behandlingId = behandlingId, aktør = adopsjon.aktør, adopsjonsdato = adopsjon.adopsjonsdato)
            adopsjonRepository.save(nyAdopsjon)
        }
    }
}
