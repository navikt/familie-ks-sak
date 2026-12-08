package no.nav.familie.ks.sak.api.dto

import no.nav.familie.ks.sak.common.exception.FunksjonellFeil
import no.nav.familie.ks.sak.data.lagBrevmottakerDto
import no.nav.familie.ks.sak.datagenerator.lagBrevmottakerDb
import no.nav.familie.ks.sak.kjerne.brev.mottaker.MottakerType
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BrevmottakerDtoKtTest {
    @Nested
    inner class TilDomene {
        @Test
        fun `skal mappe feltene og bruke behandlingId uten å gjenbruke mottakerId`() {
            // Arrange
            val dto =
                lagBrevmottakerDto(
                    id = 5,
                    type = MottakerType.VERGE,
                    navn = "  Verge Vergesen  ",
                    adresselinje1 = "  Adresse 1  ",
                    adresselinje2 = "  Adresse 2  ",
                    postnummer = " 0661 ",
                    poststed = " Oslo ",
                    landkode = "no",
                )

            // Act
            val brevmottaker = dto.tilDomene(behandlingId = 200)

            // Assert
            assertThat(brevmottaker).isEqualTo(
                lagBrevmottakerDb(
                    id = 0,
                    behandlingId = 200,
                    type = MottakerType.VERGE,
                    navn = "Verge Vergesen",
                    adresselinje1 = "Adresse 1",
                    adresselinje2 = "Adresse 2",
                    postnummer = "0661",
                    poststed = "Oslo",
                    landkode = "NO",
                ),
            )
        }

        @Test
        fun `skal bevare manglende adresselinje og tomt postnummer og poststed for utenlandsk adresse`() {
            // Arrange
            val dto = lagBrevmottakerDto(adresselinje2 = null, postnummer = "", poststed = "", landkode = "SE")

            // Act
            val brevmottaker = dto.tilDomene(behandlingId = 1)

            // Assert
            assertThat(brevmottaker.adresselinje2).isNull()
            assertThat(brevmottaker.postnummer).isEmpty()
            assertThat(brevmottaker.poststed).isEmpty()
            assertThat(brevmottaker.landkode).isEqualTo("SE")
        }

        @Test
        fun `skal mappe blank adresselinje 2 til tom streng`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, adresselinje2 = "   ", landkode = "NO")

            // Act
            val brevmottaker = dto.tilDomene(behandlingId = 200)

            // Assert
            assertThat(brevmottaker.adresselinje2).isEmpty()
        }

        @Test
        fun `skal avvise blanktegn i obligatoriske norske felt og landkode`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, landkode = "NO")
            val ugyldigeFelter =
                listOf(
                    "Navn" to dto.copy(navn = " "),
                    "Adresselinje 1" to dto.copy(adresselinje1 = " "),
                    "Postnummer" to dto.copy(postnummer = "  "),
                    "Poststed" to dto.copy(poststed = "   "),
                    "Landkode" to dto.copy(landkode = " "),
                )

            // Act & Assert
            ugyldigeFelter.forEach { (felt, ugyldigDto) ->
                assertThatThrownBy { ugyldigDto.tilDomene(behandlingId = 200) }
                    .isInstanceOf(FunksjonellFeil::class.java)
                    .hasMessageContaining(felt)
            }
        }

        @Test
        fun `skal trimme alle felt med medTrimmedeFelter uten å endre originalen`() {
            // Arrange
            val dto =
                lagBrevmottakerDto(
                    navn = "  Verge Vergesen  ",
                    adresselinje1 = "  Adresse 1  ",
                    adresselinje2 = "  Adresse 2  ",
                    postnummer = " 0661 ",
                    poststed = " Oslo ",
                    landkode = " no ",
                )

            // Act
            val trimmetDto = dto.medTrimmedeFelter()

            // Assert
            assertThat(trimmetDto).isEqualTo(
                dto.copy(
                    navn = "Verge Vergesen",
                    adresselinje1 = "Adresse 1",
                    adresselinje2 = "Adresse 2",
                    postnummer = "0661",
                    poststed = "Oslo",
                    landkode = "NO",
                ),
            )
            assertThat(dto.navn).isEqualTo("  Verge Vergesen  ")
            assertThat(dto.adresselinje1).isEqualTo("  Adresse 1  ")
        }

        @Test
        fun `skal avvise navn på 81 tegn før trimming`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, navn = " ${"a".repeat(79)} ", landkode = "NO")

            // Act & Assert
            assertThatThrownBy { dto.tilDomene(behandlingId = 200) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("80 tegn")
        }

        @Test
        fun `skal avvise adresselinje 1 på 81 tegn før trimming`() {
            // Arrange
            val dto =
                lagBrevmottakerDto(
                    type = MottakerType.FULLMEKTIG,
                    adresselinje1 = " ${"a".repeat(79)} ",
                    landkode = "NO",
                )

            // Act & Assert
            assertThatThrownBy { dto.tilDomene(behandlingId = 200) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("80 tegn")
        }

        @Test
        fun `skal avvise adresselinje 2 på 81 tegn før trimming`() {
            // Arrange
            val dto =
                lagBrevmottakerDto(
                    type = MottakerType.FULLMEKTIG,
                    adresselinje2 = " ${"a".repeat(79)} ",
                    landkode = "NO",
                )

            // Act & Assert
            assertThatThrownBy { dto.tilDomene(behandlingId = 200) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("80 tegn")
        }

        @Test
        fun `skal godta norsk postnummer med bokstaver og ti tegn`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, postnummer = "AB12-CD34X", landkode = "NO")

            // Act
            val brevmottaker = dto.tilDomene(behandlingId = 200)

            // Assert
            assertThat(brevmottaker.postnummer).isEqualTo("AB12-CD34X")
        }

        @Test
        fun `skal avvise postnummer på elleve tegn før trimming`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, postnummer = " ${"a".repeat(10)}", landkode = "NO")

            // Act & Assert
            assertThatThrownBy { dto.tilDomene(behandlingId = 200) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("10 tegn")
        }

        @Test
        fun `skal avvise poststed på 51 tegn før trimming`() {
            // Arrange
            val dto = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, poststed = " ${"a".repeat(49)} ", landkode = "NO")

            // Act & Assert
            assertThatThrownBy { dto.tilDomene(behandlingId = 200) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("50 tegn")
        }
    }

    @Nested
    inner class Fra {
        @Test
        fun `skal mappe alle feltene fra lagret brevmottaker`() {
            // Arrange
            val brevmottaker =
                lagBrevmottakerDb(
                    id = 5,
                    type = MottakerType.VERGE,
                    navn = "Verge Vergesen",
                    adresselinje1 = "Adresse 1",
                    adresselinje2 = "Adresse 2",
                    postnummer = "0661",
                    poststed = "Oslo",
                    landkode = "NO",
                )

            // Act
            val dto = BrevmottakerDto.fra(brevmottaker)

            // Assert
            assertThat(dto).isEqualTo(
                lagBrevmottakerDto(
                    id = 5,
                    type = MottakerType.VERGE,
                    navn = "Verge Vergesen",
                    adresselinje1 = "Adresse 1",
                    adresselinje2 = "Adresse 2",
                    postnummer = "0661",
                    poststed = "Oslo",
                    landkode = "NO",
                ),
            )
        }
    }

    @Test
    fun `harGyldigAdresse skal returnere true hvis brevmottakeren er norsk og har postnummer og poststed satt`() {
        // Arrange
        val brevmottaker =
            lagBrevmottakerDto(
                id = 12343,
                type = MottakerType.FULLMEKTIG,
                postnummer = "0661",
                poststed = "Oslo",
                landkode = "NO",
            )

        // Act
        val beslutning = brevmottaker.harGyldigAdresse()

        // Assert
        assertThat(beslutning).isTrue()
    }

    @Test
    fun `harGyldigAdresse skal returnere true hvis brevmottakeren er utenlandsk og har postnummer og poststed satt til tomme strenger`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDto(id = 12343, postnummer = "", poststed = "", landkode = "SE")

        // Act
        val beslutning = brevmottaker.harGyldigAdresse()

        // Assert
        assertThat(beslutning).isTrue()
    }

    @Test
    fun `harGyldigAdresse skal returnere false hvis brevmottakeren er norsk og har postnummer og poststed satt til tomme strenger`() {
        // Arrange
        val brevmottaker =
            lagBrevmottakerDto(
                id = 12343,
                type = MottakerType.FULLMEKTIG,
                postnummer = "",
                poststed = "",
                landkode = "NO",
            )

        // Act
        val beslutning = brevmottaker.harGyldigAdresse()

        // Assert
        assertThat(beslutning).isFalse()
    }

    @Test
    fun `harGyldigAdresse skal returnere false hvis brevmottakeren er utenlandsk og har postnummer og poststed satt`() {
        // Arrange
        val brevmottaker = lagBrevmottakerDto(id = 12343, postnummer = "0000", poststed = "Stockholm", landkode = "SE")

        // Act
        val beslutning = brevmottaker.harGyldigAdresse()

        // Assert
        assertThat(beslutning).isFalse()
    }
}
