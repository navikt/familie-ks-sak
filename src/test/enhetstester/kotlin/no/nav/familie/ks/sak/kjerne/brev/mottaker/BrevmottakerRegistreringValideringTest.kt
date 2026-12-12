package no.nav.familie.ks.sak.kjerne.brev.mottaker

import no.nav.familie.ks.sak.api.dto.BrevmottakerDto
import no.nav.familie.ks.sak.common.exception.FunksjonellFeil
import no.nav.familie.ks.sak.data.lagBrevmottakerDto
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BrevmottakerRegistreringValideringTest {
    @Nested
    inner class ValiderFelter {
        @Test
        fun `skal godta navn og adresselinjer på 80 tegn og beholde innledende og etterfølgende blanktegn`() {
            // Arrange
            val brevmottaker =
                lagMottaker(
                    navn = " ${"N".repeat(78)} ",
                    adresselinje1 = " ${"A".repeat(78)} ",
                    adresselinje2 = " ${"B".repeat(78)} ",
                )

            // Act
            BrevmottakerRegistreringValidering.validerFelter(brevmottaker)

            // Assert
            assertThat(brevmottaker.navn).isEqualTo(" ${"N".repeat(78)} ")
            assertThat(brevmottaker.adresselinje1).isEqualTo(" ${"A".repeat(78)} ")
            assertThat(brevmottaker.adresselinje2).isEqualTo(" ${"B".repeat(78)} ")
        }

        @Test
        fun `skal avvise tomt navn navn med bare blanktegn og navn på 81 tegn`() {
            // Arrange
            val ugyldigeNavn = listOf("", "   ", "N".repeat(81))

            // Act & Assert
            ugyldigeNavn.forEach { navn ->
                val feil = forventAvvist { BrevmottakerRegistreringValidering.validerFelter(lagMottaker(navn = navn)) }
                assertThat(feil.message).isEqualTo("Navn må fylles ut og kan ikke være lengre enn 80 tegn.")
            }
        }

        @Test
        fun `skal avvise tom adresselinje 1 adresselinje 1 med bare blanktegn og adresselinje 1 på 81 tegn`() {
            // Arrange
            val ugyldigeAdresselinjer = listOf("", "   ", "A".repeat(81))

            // Act & Assert
            ugyldigeAdresselinjer.forEach { adresselinje ->
                val feil =
                    forventAvvist {
                        BrevmottakerRegistreringValidering.validerFelter(lagMottaker(adresselinje1 = adresselinje))
                    }
                assertThat(feil.message).isEqualTo("Adresselinje 1 må fylles ut og kan ikke være lengre enn 80 tegn.")
            }
        }

        @Test
        fun `skal godta adresselinje 2 som null tom bare blanktegn eller 80 tegn`() {
            // Arrange
            val valgfriAdresselinjer: List<String?> = listOf(null, "", "   ", "B".repeat(80))

            // Act & Assert
            valgfriAdresselinjer.forEach { adresselinje ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerFelter(lagMottaker(adresselinje2 = adresselinje))
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise adresselinje 2 på 81 tegn`() {
            // Arrange
            val brevmottaker = lagMottaker(adresselinje2 = "B".repeat(81))

            // Act & Assert
            forventAvvist { BrevmottakerRegistreringValidering.validerFelter(brevmottaker) }
        }

        @Test
        fun `skal godta landkode NO og landkode med to tegn uten kodeverksoppslag`() {
            // Arrange
            val brevmottakere =
                listOf(
                    lagMottaker(landkode = "NO"),
                    lagUtenlandskMottaker(landkode = "zz"),
                )

            // Act & Assert
            brevmottakere.forEach { brevmottaker ->
                assertThatCode { BrevmottakerRegistreringValidering.validerFelter(brevmottaker) }
                    .doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise tom landkode landkode med feil lengde blanktegn i kantene og landkode XU`() {
            // Arrange
            val ugyldigeLandkoder = listOf("", "  ", "N", "NOR", " N", "N ", "XU", "xu", "xU")

            // Act & Assert
            ugyldigeLandkoder.forEach { landkode ->
                val feil =
                    forventAvvist {
                        BrevmottakerRegistreringValidering.validerFelter(lagUtenlandskMottaker(landkode = landkode))
                    }
                assertThat(feil.message).isEqualTo("Landkode må bestå av to tegn og kan ikke være XU.")
            }
        }

        @Test
        fun `skal avvise bruker med utenlandsk adresse og landkode NO`() {
            // Arrange
            val landkoder = listOf("NO", "no", "nO")

            // Act & Assert
            landkoder.forEach { landkode ->
                forventAvvist {
                    BrevmottakerRegistreringValidering.validerFelter(
                        lagMottaker(type = MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, landkode = landkode),
                    )
                }
            }
        }

        @Test
        fun `skal godta norsk postnummer med bokstaver vilkårlig lengde og blanktegn rundt verdi`() {
            // Arrange
            val postnumre = listOf("A1", "1234567890", " 1 ")

            // Act & Assert
            postnumre.forEach { postnummer ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerFelter(lagMottaker(postnummer = postnummer))
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise tomt norsk postnummer postnummer med bare blanktegn og postnummer på 11 tegn`() {
            // Arrange
            val ugyldigePostnumre = listOf("", "  ", "1".repeat(11))

            // Act & Assert
            ugyldigePostnumre.forEach { postnummer ->
                val feil =
                    forventAvvist {
                        BrevmottakerRegistreringValidering.validerFelter(lagMottaker(postnummer = postnummer))
                    }
                assertThat(feil.message).isEqualTo("Postnummer må fylles ut og kan ikke være lengre enn 10 tegn.")
            }
        }

        @Test
        fun `skal godta norsk poststed med verdi på 50 tegn og blanktegn rundt verdi`() {
            // Arrange
            val poststeder = listOf("P".repeat(50), " P ")

            // Act & Assert
            poststeder.forEach { poststed ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerFelter(lagMottaker(poststed = poststed))
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise tomt norsk poststed poststed med bare blanktegn og poststed på 51 tegn`() {
            // Arrange
            val ugyldigePoststeder = listOf("", "   ", "P".repeat(51))

            // Act & Assert
            ugyldigePoststeder.forEach { poststed ->
                val feil =
                    forventAvvist {
                        BrevmottakerRegistreringValidering.validerFelter(lagMottaker(poststed = poststed))
                    }
                assertThat(feil.message).isEqualTo("Poststed må fylles ut og kan ikke være lengre enn 50 tegn.")
            }
        }

        @Test
        fun `skal godta utenlandsk adresse med tomt postnummer og poststed`() {
            // Arrange
            val brevmottaker = lagUtenlandskMottaker(postnummer = "", poststed = "")

            // Act & Assert
            assertThatCode { BrevmottakerRegistreringValidering.validerFelter(brevmottaker) }
                .doesNotThrowAnyException()
        }

        @Test
        fun `skal avvise utenlandsk adresse med utfylt postnummer eller poststed inkludert blanktegn`() {
            // Arrange
            val ugyldigeMottakere =
                listOf(
                    lagUtenlandskMottaker(postnummer = "1234"),
                    lagUtenlandskMottaker(poststed = "Oslo"),
                    lagUtenlandskMottaker(postnummer = " "),
                    lagUtenlandskMottaker(poststed = " "),
                )

            // Act & Assert
            ugyldigeMottakere.forEach { brevmottaker ->
                forventAvvist { BrevmottakerRegistreringValidering.validerFelter(brevmottaker) }
            }
        }
    }

    @Nested
    inner class ValiderMottakerkombinasjon {
        @Test
        fun `skal godta alle enkelttyper når dødsbo er tillatt`() {
            // Arrange
            val mottakertyper = MottakerType.entries

            // Act & Assert
            mottakertyper.forEach { mottakertype ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerMottakerkombinasjon(
                        listOf(mottakertype),
                        tillatDødsbo = true,
                    )
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal godta alle enkelttyper unntatt dødsbo når dødsbo ikke er tillatt`() {
            // Arrange
            val mottakertyper = MottakerType.entries

            // Act & Assert
            mottakertyper.forEach { mottakertype ->
                if (mottakertype == MottakerType.DØDSBO) {
                    val feil =
                        forventAvvist {
                            BrevmottakerRegistreringValidering.validerMottakerkombinasjon(
                                listOf(mottakertype),
                                tillatDødsbo = false,
                            )
                        }
                    assertThat(feil.message).isEqualTo("Dødsbo kan ikke registreres som brevmottaker på fagsak.")
                } else {
                    assertThatCode {
                        BrevmottakerRegistreringValidering.validerMottakerkombinasjon(
                            listOf(mottakertype),
                            tillatDødsbo = false,
                        )
                    }.doesNotThrowAnyException()
                }
            }
        }

        @Test
        fun `skal godta utenlandsk bruker med fullmektig eller verge i begge rekkefølger`() {
            // Arrange
            val tillattePar =
                listOf(
                    listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG),
                    listOf(MottakerType.FULLMEKTIG, MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE),
                    listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.VERGE),
                    listOf(MottakerType.VERGE, MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE),
                )

            // Act & Assert
            tillattePar.forEach { mottakertyper ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerMottakerkombinasjon(mottakertyper, tillatDødsbo = false)
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise duplikater tre mottakere og alle ugyldige par`() {
            // Arrange
            val gyldigePar =
                setOf(
                    setOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG),
                    setOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.VERGE),
                )
            val allePar =
                MottakerType.entries.flatMap { første ->
                    MottakerType.entries.map { andre -> listOf(første, andre) }
                }
            val ugyldigeKombinasjoner =
                allePar.filterNot { it.toSet() in gyldigePar && it.distinct().size == 2 } +
                    listOf(listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG, MottakerType.VERGE))

            // Act & Assert
            ugyldigeKombinasjoner.forEach { mottakertyper ->
                forventAvvist {
                    BrevmottakerRegistreringValidering.validerMottakerkombinasjon(
                        mottakertyper,
                        tillatDødsbo = true,
                    )
                }
            }
        }

        @Test
        fun `skal gi tydelig feilmelding når fullmektig og verge velges sammen`() {
            // Arrange
            val mottakertyper = listOf(MottakerType.FULLMEKTIG, MottakerType.VERGE)

            // Act & Assert
            val feil =
                forventAvvist {
                    BrevmottakerRegistreringValidering.validerMottakerkombinasjon(mottakertyper, tillatDødsbo = false)
                }
            assertThat(feil.message).isEqualTo("Fullmektig og verge kan ikke registreres samtidig.")
        }

        @Test
        fun `skal godta tom mottakerliste`() {
            // Arrange
            val mottakertyper = emptyList<MottakerType>()

            // Act & Assert
            assertThatCode {
                BrevmottakerRegistreringValidering.validerMottakerkombinasjon(mottakertyper, tillatDødsbo = false)
            }.doesNotThrowAnyException()
        }
    }

    @Nested
    inner class ValiderFagsakMottakere {
        @Test
        fun `skal godta gyldige enkeltmottakere unntatt dødsbo`() {
            // Arrange
            val mottakertyper = MottakerType.entries.filterNot { it == MottakerType.DØDSBO }

            // Act & Assert
            mottakertyper.forEach { mottakertype ->
                assertThatCode {
                    val brevmottaker =
                        if (mottakertype == MottakerType.FULLMEKTIG || mottakertype == MottakerType.VERGE) {
                            lagMottaker(type = mottakertype, landkode = "no")
                        } else {
                            lagGyldigMottaker(mottakertype)
                        }
                    BrevmottakerRegistreringValidering.validerFagsakMottakere(listOf(brevmottaker))
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal godta utenlandsk bruker med fullmektig eller verge i begge rekkefølger`() {
            // Arrange
            val tillatteTyper =
                listOf(
                    listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG),
                    listOf(MottakerType.FULLMEKTIG, MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE),
                    listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.VERGE),
                    listOf(MottakerType.VERGE, MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE),
                )

            // Act & Assert
            tillatteTyper.forEach { mottakertyper ->
                assertThatCode {
                    BrevmottakerRegistreringValidering.validerFagsakMottakere(mottakertyper.map(::lagGyldigMottaker))
                }.doesNotThrowAnyException()
            }
        }

        @Test
        fun `skal avvise dødsbo på fagsak med egen feilmelding`() {
            // Arrange
            val dødsbo = listOf(lagMottaker(type = MottakerType.DØDSBO))

            // Act & Assert
            val feil = forventAvvist { BrevmottakerRegistreringValidering.validerFagsakMottakere(dødsbo) }
            assertThat(feil.message).isEqualTo("Dødsbo kan ikke registreres som brevmottaker på fagsak.")
        }

        @Test
        fun `skal avvise tre mottakere og alle ugyldige par på fagsak`() {
            // Arrange
            val gyldigePar =
                setOf(
                    setOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG),
                    setOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.VERGE),
                )
            val allePar =
                MottakerType.entries.flatMap { første ->
                    MottakerType.entries.map { andre -> listOf(første, andre) }
                }
            val ugyldigeMottakertyper =
                allePar.filterNot { it.toSet() in gyldigePar && it.distinct().size == 2 } +
                    listOf(listOf(MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE, MottakerType.FULLMEKTIG, MottakerType.VERGE))

            // Act & Assert
            ugyldigeMottakertyper.forEach { mottakertyper ->
                forventAvvist {
                    BrevmottakerRegistreringValidering.validerFagsakMottakere(mottakertyper.map(::lagGyldigMottaker))
                }
            }
        }

        @Test
        fun `skal godta tom mottakerliste`() {
            // Arrange
            val brevmottakere = emptyList<BrevmottakerDto>()

            // Act & Assert
            assertThatCode { BrevmottakerRegistreringValidering.validerFagsakMottakere(brevmottakere) }
                .doesNotThrowAnyException()
        }
    }

    private fun lagMottaker(
        type: MottakerType = MottakerType.FULLMEKTIG,
        navn: String = "Test Testesen",
        adresselinje1: String = "En adresse her",
        adresselinje2: String? = null,
        postnummer: String = "0661",
        poststed: String = "Oslo",
        landkode: String = "NO",
    ): BrevmottakerDto =
        lagBrevmottakerDto(
            type = type,
            navn = navn,
            adresselinje1 = adresselinje1,
            adresselinje2 = adresselinje2,
            postnummer = postnummer,
            poststed = poststed,
            landkode = landkode,
        )

    private fun lagUtenlandskMottaker(
        type: MottakerType = MottakerType.FULLMEKTIG,
        navn: String = "Test Testesen",
        adresselinje1: String = "En adresse her",
        adresselinje2: String? = null,
        postnummer: String = "",
        poststed: String = "",
        landkode: String = "SE",
    ): BrevmottakerDto = lagMottaker(type, navn, adresselinje1, adresselinje2, postnummer, poststed, landkode)

    private fun lagGyldigMottaker(type: MottakerType): BrevmottakerDto =
        if (type == MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE) {
            lagUtenlandskMottaker(type = type)
        } else {
            lagMottaker(type = type)
        }

    private fun forventAvvist(handling: () -> Unit): FunksjonellFeil {
        // Act & Assert
        val feil = assertThrows<FunksjonellFeil> { handling() }
        assertThat(feil.message).isNotBlank()
        return feil
    }
}
