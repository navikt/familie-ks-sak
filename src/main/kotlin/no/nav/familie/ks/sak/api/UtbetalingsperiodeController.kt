package no.nav.familie.ks.sak.api

import no.nav.familie.kontrakter.felles.Ressurs
import no.nav.familie.ks.sak.api.dto.UtbetalingsperiodeResponsDto
import no.nav.familie.ks.sak.config.BehandlerRolle
import no.nav.familie.ks.sak.kjerne.behandling.BehandlingService
import no.nav.familie.ks.sak.sikkerhet.AuditLoggerEvent
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/behandlinger/{behandlingId}/utbetalingsperioder")
@Validated
class UtbetalingsperiodeController(
    private val behandlingService: BehandlingService,
    private val tilgangService: TilgangService,
) {
    @GetMapping
    fun hentUtbetalingsperioder(
        @PathVariable behandlingId: Long,
    ): ResponseEntity<Ressurs<List<UtbetalingsperiodeResponsDto>>> {
        tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(
            behandlingId = behandlingId,
            event = AuditLoggerEvent.ACCESS,
            minimumBehandlerRolle = BehandlerRolle.VEILEDER,
            handling = "hente utbetalingsperioder",
        )

        return ResponseEntity.ok(Ressurs.success(behandlingService.hentUtbetalingsperioder(behandlingId = behandlingId)))
    }
}
