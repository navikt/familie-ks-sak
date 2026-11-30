package no.nav.familie.ks.sak.api

import no.nav.familie.kontrakter.felles.Ressurs
import no.nav.familie.ks.sak.api.dto.TotrinnskontrollDto
import no.nav.familie.ks.sak.api.dto.tilTotrinnskontrollDto
import no.nav.familie.ks.sak.config.BehandlerRolle
import no.nav.familie.ks.sak.kjerne.totrinnskontroll.TotrinnskontrollService
import no.nav.familie.ks.sak.sikkerhet.AuditLoggerEvent
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/totrinnskontroll")
@Validated
class TotrinnskontrollController(
    private val tilgangService: TilgangService,
    private val totrinnskontrollService: TotrinnskontrollService,
) {
    @GetMapping(path = ["/behandling/{behandlingId}"], produces = [MediaType.APPLICATION_JSON_VALUE])
    fun hentTotrinnskontrollPåBehandling(
        @PathVariable behandlingId: Long,
    ): ResponseEntity<Ressurs<TotrinnskontrollDto?>> {
        tilgangService.validerTilgangTilHandlingOgFagsakForBehandling(
            behandlingId = behandlingId,
            event = AuditLoggerEvent.ACCESS,
            minimumBehandlerRolle = BehandlerRolle.VEILEDER,
            handling = "hente totrinnskontroll",
        )

        val totrinnskontroll = totrinnskontrollService.finnAktivForBehandling(behandlingId)

        return ResponseEntity.ok(Ressurs.success(totrinnskontroll?.tilTotrinnskontrollDto()))
    }
}
