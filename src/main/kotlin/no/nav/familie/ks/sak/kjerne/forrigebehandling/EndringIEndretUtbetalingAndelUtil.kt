package no.nav.familie.ks.sak.kjerne.forrigebehandling

import no.nav.familie.ks.sak.kjerne.behandling.steg.behandlingsresultat.tilPeriode
import no.nav.familie.ks.sak.kjerne.endretutbetaling.domene.EndretUtbetalingAndel
import no.nav.familie.ks.sak.kjerne.endretutbetaling.domene.Årsak
import no.nav.familie.tidslinje.Tidslinje
import no.nav.familie.tidslinje.tilTidslinje
import no.nav.familie.tidslinje.utvidelser.kombiner
import no.nav.familie.tidslinje.utvidelser.kombinerMed
import java.math.BigDecimal
import java.time.YearMonth

object EndringIEndretUtbetalingAndelUtil {
    fun utledEndringstidspunktForEndretUtbetalingAndel(
        nåværendeEndretAndeler: List<EndretUtbetalingAndel>,
        forrigeEndretAndeler: List<EndretUtbetalingAndel>,
    ): YearMonth? {
        val nåværendeAktører = nåværendeEndretAndeler.flatMap { it.aktører }.distinct()
        val forrigeAktører = forrigeEndretAndeler.flatMap { it.aktører }.distinct()
        val alleAktører = (nåværendeAktører + forrigeAktører).distinct()

        val endringIEndretUtbetalingTidslinjer =
            alleAktører
                .map { aktør ->
                    lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        nåværendeEndretAndelerForPerson = nåværendeEndretAndeler.filter { it.aktører.contains(aktør) },
                        forrigeEndretAndelerForPerson = forrigeEndretAndeler.filter { it.aktører.contains(aktør) },
                    )
                }.kombiner { finnesMinstEnEndringIPeriode(it) }

        return endringIEndretUtbetalingTidslinjer.tilFørsteEndringstidspunkt()
    }

    fun lagEndringIEndretUbetalingAndelPerPersonTidslinje(
        nåværendeEndretAndelerForPerson: List<EndretUtbetalingAndel>,
        forrigeEndretAndelerForPerson: List<EndretUtbetalingAndel>,
    ): Tidslinje<Boolean> {
        val nåværendeTidslinje = nåværendeEndretAndelerForPerson.map { it.tilPeriode() }.tilTidslinje()
        val forrigeTidslinje = forrigeEndretAndelerForPerson.map { it.tilPeriode() }.tilTidslinje()

        val endringerTidslinje =
            nåværendeTidslinje.kombinerMed(forrigeTidslinje) { nåværende, forrige ->
                val erFulltidsplassIBarnehageAugust2024MedEksplisittAvslag = nåværende?.årsak == Årsak.FULLTIDSPLASS_I_BARNEHAGE_AUGUST_2024 && nåværende.erEksplisittAvslagPåSøknad == true
                // Allerede utbetalt med prosent > 0 endrer ikke utbetalingen, se AndelTilkjentYtelseMedEndretUtbetalingBehandler
                val erNyAlleredeUtbetaltSomFortsattSkalUtbetalesMedEksplisittAvslag =
                    forrige == null &&
                        nåværende?.årsak == Årsak.ALLEREDE_UTBETALT &&
                        (nåværende.prosent ?: BigDecimal.ZERO) > BigDecimal.ZERO &&
                        nåværende.erEksplisittAvslagPåSøknad == true
                (
                    nåværende?.årsak != forrige?.årsak &&
                        !erFulltidsplassIBarnehageAugust2024MedEksplisittAvslag &&
                        !erNyAlleredeUtbetaltSomFortsattSkalUtbetalesMedEksplisittAvslag
                )
            }

        return endringerTidslinje
    }

    private fun finnesMinstEnEndringIPeriode(
        endringer: Iterable<Boolean>,
    ): Boolean = endringer.any { it }
}
