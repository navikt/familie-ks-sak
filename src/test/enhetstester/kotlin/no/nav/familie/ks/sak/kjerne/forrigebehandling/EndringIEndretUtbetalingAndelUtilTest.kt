package no.nav.familie.ks.sak.kjerne.forrigebehandling

import no.nav.familie.ks.sak.common.util.førsteDagIInneværendeMåned
import no.nav.familie.ks.sak.common.util.sisteDagIInneværendeMåned
import no.nav.familie.ks.sak.data.lagEndretUtbetalingAndel
import no.nav.familie.ks.sak.data.randomAktør
import no.nav.familie.ks.sak.kjerne.endretutbetaling.domene.Årsak
import no.nav.familie.tidslinje.utvidelser.tilPerioder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.YearMonth

class EndringIEndretUtbetalingAndelUtilTest {
    private val jan22 = YearMonth.of(2022, 1)
    private val aug22 = YearMonth.of(2022, 8)
    private val sep22 = YearMonth.of(2022, 9)
    private val des22 = YearMonth.of(2022, 12)

    @Nested
    inner class UtledEndringstidspunktForEndretUtbetalingAndelTest {
        @Test
        fun `Skal utlede riktig endringstidspunkt når årsak er endret`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ETTERBETALING_3MND,
                )

            val nåværendeEndretAndel = forrigeEndretAndel.copy(årsak = Årsak.ALLEREDE_UTBETALT)

            // Act
            val endringstidspunkt =
                EndringIEndretUtbetalingAndelUtil.utledEndringstidspunktForEndretUtbetalingAndel(
                    forrigeEndretAndeler = listOf(forrigeEndretAndel),
                    nåværendeEndretAndeler = listOf(nåværendeEndretAndel),
                )

            // Assert
            assertThat(jan22).isEqualTo(endringstidspunkt)
        }

        @Test
        fun `Endring av prosent skal ikke trigge at endringstidspunktet blir endret`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            val nåværendeEndretAndel = forrigeEndretAndel.copy(prosent = BigDecimal(100))

            // Act
            val endringstidspunkt =
                EndringIEndretUtbetalingAndelUtil.utledEndringstidspunktForEndretUtbetalingAndel(
                    forrigeEndretAndeler = listOf(forrigeEndretAndel),
                    nåværendeEndretAndeler = listOf(nåværendeEndretAndel),
                )

            // Assert
            assertNull(endringstidspunkt)
        }

        @Test
        fun `Skal utlede riktig endringstidspunkt når det har vært endring på årsak på et av to barn`() {
            // Arrange
            val barn1 = randomAktør()
            val barn2 = randomAktør()

            val forrigeEndretAndelBarn1 =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn1),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            val forrigeEndretAndelBarn2 =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn2),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ETTERBETALING_3MND,
                )

            // Act
            val endringstidspunkt =
                EndringIEndretUtbetalingAndelUtil.utledEndringstidspunktForEndretUtbetalingAndel(
                    forrigeEndretAndeler = listOf(forrigeEndretAndelBarn1, forrigeEndretAndelBarn2),
                    nåværendeEndretAndeler =
                        listOf(
                            forrigeEndretAndelBarn1,
                            forrigeEndretAndelBarn2.copy(årsak = Årsak.ALLEREDE_UTBETALT),
                        ),
                )
            // Assert
            assertThat(jan22).isEqualTo(endringstidspunkt)
        }
    }

    @Nested
    inner class LagEndringIEndretUbetalingAndelPerPersonTidslinje {
        @Test
        fun `Skal ha endret periode hvis årsak er endret`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ETTERBETALING_3MND,
                )

            val nåværendeEndretAndel = forrigeEndretAndel.copy(årsak = Årsak.ALLEREDE_UTBETALT)

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = listOf(forrigeEndretAndel),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(1).isEqualTo(perioderMedEndring.size)
            assertThat(jan22.førsteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().fom)
            assertThat(aug22.sisteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().tom)
        }

        @Test
        fun `Skal ikke ha noen endrede perioder hvis kun prosent er endret`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            val nåværendeEndretAndel = forrigeEndretAndel.copy(prosent = BigDecimal(100))

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = listOf(forrigeEndretAndel),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertTrue(perioderMedEndring.isEmpty())
        }

        @Test
        fun `Skal returnere endret periode hvis et av to barn har endring på årsak`() {
            // Arrange
            val barn1 = randomAktør()
            val barn2 = randomAktør()

            val forrigeEndretAndelBarn1 =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn1),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            val forrigeEndretAndelBarn2 =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn2),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ETTERBETALING_3MND,
                )

            // Act
            val perioderMedEndring =
                listOf(barn1, barn2)
                    .map {
                        EndringIEndretUtbetalingAndelUtil.lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                            forrigeEndretAndelerForPerson = listOf(forrigeEndretAndelBarn1, forrigeEndretAndelBarn2).filter { endretAndel -> endretAndel.aktører.contains(it) },
                            nåværendeEndretAndelerForPerson = listOf(forrigeEndretAndelBarn1, forrigeEndretAndelBarn2.copy(årsak = Årsak.ALLEREDE_UTBETALT)).filter { endretAndel -> endretAndel.aktører.contains(it) },
                        )
                    }.flatMap { it.tilPerioder() }
                    .filter { it.verdi == true }

            // Assert
            assertThat(1).isEqualTo(perioderMedEndring.size)
            assertThat(jan22.førsteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().fom)
            assertThat(aug22.sisteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().tom)
        }

        @Test
        fun `Skal noen endrede perioder hvis eneste endring er at perioden blir lenger`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            val nåværendeEndretAndel = forrigeEndretAndel.copy(tom = des22)

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = listOf(forrigeEndretAndel),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(1).isEqualTo(perioderMedEndring.size)
            assertThat(sep22.førsteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().fom)
            assertThat(des22.sisteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().tom)
        }

        @Test
        fun `Skal ha endrede perioder hvis endringsperiode oppstår i nåværende behandling`() {
            // Arrange
            val barn = randomAktør()
            val nåværendeEndretAndel =
                lagEndretUtbetalingAndel(
                    behandlingId = 0,
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                )

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = emptyList(),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(1).isEqualTo(perioderMedEndring.size)
            assertThat(jan22.førsteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().fom)
            assertThat(aug22.sisteDagIInneværendeMåned()).isEqualTo(perioderMedEndring.single().tom)
        }

        @Test
        fun `skal ikke ha endrede perioder når ny allerede utbetalt med 100 prosent er eksplisitt avslag`() {
            // Arrange
            val nåværendeEndretAndel =
                lagEndretUtbetalingAndel(
                    prosent = BigDecimal(100),
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                    erEksplisittAvslagPåSøknad = true,
                )

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = emptyList(),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(perioderMedEndring).isEmpty()
        }

        @Test
        fun `skal ha endrede perioder når ny allerede utbetalt med eksplisitt avslag har 0 prosent`() {
            // Arrange
            val nåværendeEndretAndel =
                lagEndretUtbetalingAndel(
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                    erEksplisittAvslagPåSøknad = true,
                )

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = emptyList(),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(perioderMedEndring).hasSize(1)
        }

        @Test
        fun `skal ha endrede perioder når ny allerede utbetalt med 100 prosent ikke er eksplisitt avslag`() {
            // Arrange
            val nåværendeEndretAndel =
                lagEndretUtbetalingAndel(
                    prosent = BigDecimal(100),
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ALLEREDE_UTBETALT,
                    erEksplisittAvslagPåSøknad = false,
                )

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = emptyList(),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(perioderMedEndring).hasSize(1)
        }

        @Test
        fun `skal ha endrede perioder når allerede utbetalt med 100 prosent og eksplisitt avslag erstatter en annen årsak`() {
            // Arrange
            val barn = randomAktør()
            val forrigeEndretAndel =
                lagEndretUtbetalingAndel(
                    aktører = setOf(barn),
                    prosent = BigDecimal.ZERO,
                    periodeFom = jan22,
                    periodeTom = aug22,
                    årsak = Årsak.ETTERBETALING_3MND,
                )
            val nåværendeEndretAndel =
                forrigeEndretAndel.copy(
                    prosent = BigDecimal(100),
                    årsak = Årsak.ALLEREDE_UTBETALT,
                    erEksplisittAvslagPåSøknad = true,
                )

            // Act
            val perioderMedEndring =
                EndringIEndretUtbetalingAndelUtil
                    .lagEndringIEndretUbetalingAndelPerPersonTidslinje(
                        forrigeEndretAndelerForPerson = listOf(forrigeEndretAndel),
                        nåværendeEndretAndelerForPerson = listOf(nåværendeEndretAndel),
                    ).tilPerioder()
                    .filter { it.verdi == true }

            // Assert
            assertThat(perioderMedEndring).hasSize(1)
        }
    }
}
