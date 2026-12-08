package no.nav.familie.ks.sak.datagenerator

import no.nav.familie.ks.sak.api.dto.UtbetalingsperiodeDetaljDto
import no.nav.familie.ks.sak.api.dto.UtbetalingsperiodeResponsDto
import java.time.LocalDate

fun lagUtbetalingsperiodeResponsDto(
    periodeFom: LocalDate = LocalDate.now().minusYears(1),
    periodeTom: LocalDate = LocalDate.now().plusYears(1),
    antallBarn: Int = 1,
    utbetaltPerMnd: Int = 7500,
    utbetalingsperiodeDetaljer: List<UtbetalingsperiodeDetaljDto> = emptyList(),
) = UtbetalingsperiodeResponsDto(
    periodeFom = periodeFom,
    periodeTom = periodeTom,
    antallBarn = antallBarn,
    utbetaltPerMnd = utbetaltPerMnd,
    utbetalingsperiodeDetaljer = utbetalingsperiodeDetaljer,
)
