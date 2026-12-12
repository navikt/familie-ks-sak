package no.nav.familie.ks.sak.api

import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import no.nav.familie.ks.sak.api.dto.BrevmottakerDto
import no.nav.familie.ks.sak.api.dto.ManueltBrevDto
import no.nav.familie.ks.sak.common.exception.FunksjonellFeil
import no.nav.familie.ks.sak.common.exception.RolleTilgangskontrollFeil
import no.nav.familie.ks.sak.config.BehandlerRolle
import no.nav.familie.ks.sak.data.lagBrevmottakerDto
import no.nav.familie.ks.sak.data.lagFagsak
import no.nav.familie.ks.sak.data.randomFnr
import no.nav.familie.ks.sak.kjerne.behandling.BehandlingService
import no.nav.familie.ks.sak.kjerne.brev.BrevService
import no.nav.familie.ks.sak.kjerne.brev.domene.maler.Brevmal
import no.nav.familie.ks.sak.kjerne.brev.mottaker.MottakerType
import no.nav.familie.ks.sak.kjerne.fagsak.FagsakService
import no.nav.familie.ks.sak.sikkerhet.AuditLoggerEvent
import no.nav.familie.ks.sak.sikkerhet.TilgangService
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class BrevControllerEnhetTest {
    private val brevService = mockk<BrevService>()
    private val tilgangService = mockk<TilgangService>()
    private val fagsakService = mockk<FagsakService>()

    private val brevController =
        BrevController(
            brevService = brevService,
            genererBrevService = mockk(),
            tilgangService = tilgangService,
            behandlingService = mockk<BehandlingService>(),
            vedtakService = mockk(),
            fagsakService = fagsakService,
        )

    @Nested
    inner class SendBrevPåFagsak {
        private val fagsak = lagFagsak(id = 1L)
        private val mottakerIdent = randomFnr()
        private val manueltBrevDto = ManueltBrevDto(brevmal = Brevmal.INFORMASJONSBREV_DELT_BOSTED, mottakerIdent = mottakerIdent)

        @BeforeEach
        fun setUp() {
            justRun { tilgangService.validerTilgangTilHandlingOgFagsak(any(), any(), any(), any()) }
            justRun { tilgangService.validerTilgangTilHandlingOgPersoner(any(), any(), any(), any()) }
            every { fagsakService.hentFagsak(fagsak.id) } returns fagsak
            every { fagsakService.hentMinimalFagsak(fagsakId = fagsak.id) } returns mockk()
            every { brevService.leggTilEnhet(fagsak.id, manueltBrevDto) } returns manueltBrevDto
            justRun { brevService.sendBrev(fagsak = fagsak, manueltBrevDto = manueltBrevDto) }
        }

        @Test
        fun `skal validere tilgang til fagsaken og mottakeren før brevet sendes`() {
            // Act
            brevController.sendBrevPåFagsak(fagsakId = fagsak.id, manueltBrevDto = manueltBrevDto)

            // Assert
            verifyOrder {
                tilgangService.validerTilgangTilHandlingOgFagsak(
                    fagsakId = fagsak.id,
                    event = AuditLoggerEvent.UPDATE,
                    minimumBehandlerRolle = BehandlerRolle.SAKSBEHANDLER,
                    handling = "sende brev",
                )
                tilgangService.validerTilgangTilHandlingOgPersoner(
                    personIdenter = listOf(mottakerIdent),
                    event = AuditLoggerEvent.UPDATE,
                    minimumBehandlerRolle = BehandlerRolle.SAKSBEHANDLER,
                    handling = "sende brev",
                )
                brevService.sendBrev(fagsak = fagsak, manueltBrevDto = manueltBrevDto)
            }
        }

        @Test
        fun `skal ikke sende brev når saksbehandler mangler tilgang til fagsaken`() {
            // Arrange
            every {
                tilgangService.validerTilgangTilHandlingOgFagsak(fagsak.id, AuditLoggerEvent.UPDATE, BehandlerRolle.SAKSBEHANDLER, "sende brev")
            } throws RolleTilgangskontrollFeil("Mangler tilgang til fagsaken")

            // Act & Assert
            assertThrows<RolleTilgangskontrollFeil> {
                brevController.sendBrevPåFagsak(fagsakId = fagsak.id, manueltBrevDto = manueltBrevDto)
            }

            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
            verify(exactly = 0) { fagsakService.hentMinimalFagsak(any()) }
        }

        @Test
        fun `skal ikke sende brev når saksbehandler mangler tilgang til mottakeren`() {
            // Arrange
            every {
                tilgangService.validerTilgangTilHandlingOgPersoner(listOf(mottakerIdent), AuditLoggerEvent.UPDATE, BehandlerRolle.SAKSBEHANDLER, "sende brev")
            } throws RolleTilgangskontrollFeil("Mangler tilgang til mottakeren")

            // Act & Assert
            assertThrows<RolleTilgangskontrollFeil> {
                brevController.sendBrevPåFagsak(fagsakId = fagsak.id, manueltBrevDto = manueltBrevDto)
            }

            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal avvise navn på 81 tegn før fagsak hentes eller utsending starter`() {
            // Arrange
            val dto = brevMedMottakere(listOf(norskMottaker().copy(navn = " ${"N".repeat(79)} ")))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("80 tegn")
            verify(exactly = 0) { fagsakService.hentFagsak(any()) }
            verify(exactly = 0) { brevService.leggTilEnhet(any(), any()) }
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal avvise blanktegn i obligatoriske mottakerfelt før utsending starter`() {
            // Arrange
            val ugyldigeDtoer =
                listOf(
                    brevMedMottakere(listOf(norskMottaker().copy(navn = " "))),
                    brevMedMottakere(listOf(norskMottaker().copy(adresselinje1 = " "))),
                    brevMedMottakere(listOf(norskMottaker().copy(postnummer = " "))),
                    brevMedMottakere(listOf(norskMottaker().copy(poststed = " "))),
                )

            // Act & Assert
            ugyldigeDtoer.forEach { dto ->
                assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }
                    .isInstanceOf(FunksjonellFeil::class.java)
            }
            verify(exactly = 0) { brevService.leggTilEnhet(any(), any()) }
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal avvise fullmektig sammen med verge før utsending starter`() {
            // Arrange
            val dto = brevMedMottakere(listOf(norskMottaker(), norskMottaker().copy(type = MottakerType.VERGE)))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("Fullmektig og verge")
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal avvise to fullmektiger før utsending starter`() {
            // Arrange
            val dto = brevMedMottakere(listOf(norskMottaker(), norskMottaker().copy(navn = "En annen fullmektig")))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("Samme mottakertype")
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal avvise dødsbo på fagsak før utsending starter`() {
            // Arrange
            val dto = brevMedMottakere(listOf(norskMottaker().copy(type = MottakerType.DØDSBO)))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }
                .isInstanceOf(FunksjonellFeil::class.java)
                .hasMessageContaining("på fagsak")
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @ParameterizedTest
        @EnumSource(value = MottakerType::class, names = ["FULLMEKTIG", "VERGE"])
        fun `skal sende fagsakbrev til utenlandsbruker sammen med fullmektig eller verge`(type: MottakerType) {
            // Arrange
            val utenlandsbruker =
                norskMottaker().copy(
                    type = MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE,
                    landkode = "SE",
                    postnummer = "",
                    poststed = "",
                )
            val dto = brevMedMottakere(listOf(utenlandsbruker, norskMottaker().copy(type = type)))
            klargjørUtsending(dto)

            // Act
            val respons = brevController.sendBrevPåFagsak(fagsak.id, dto)

            // Assert
            assertThat(respons.body?.status).isEqualTo(no.nav.familie.kontrakter.felles.Ressurs.Status.SUKSESS)
            verify(exactly = 1) { brevService.sendBrev(fagsak = fagsak, manueltBrevDto = dto) }
        }

        @Test
        fun `skal godta norsk postnummer med bokstaver og ti tegn i fagsakutsending`() {
            // Arrange
            val dto = brevMedMottakere(listOf(norskMottaker().copy(postnummer = "AB12-CD34X")))
            klargjørUtsending(dto)

            // Act
            brevController.sendBrevPåFagsak(fagsak.id, dto)

            // Assert
            verify(exactly = 1) { brevService.sendBrev(fagsak = fagsak, manueltBrevDto = dto) }
        }

        @Test
        fun `skal trimme mottakerfelt før fagsakbrev legges til enhet og sendes`() {
            // Arrange
            val mottakere =
                listOf(
                    norskMottaker().copy(
                        navn = "  ${"N".repeat(76)}  ",
                        adresselinje1 = " Gateveien ",
                        adresselinje2 = "   ",
                        postnummer = " 0661 ",
                        poststed = " Oslo ",
                        landkode = "NO",
                    ),
                    norskMottaker().copy(
                        type = MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE,
                        navn = " Utenlandsk bruker ",
                        adresselinje1 = " Utenlandsk gate ",
                        adresselinje2 = null,
                        landkode = "SE",
                        postnummer = "",
                        poststed = "",
                    ),
                )
            val dto = brevMedMottakere(mottakere)
            val trimmedeMottakere =
                listOf(
                    mottakere[0].copy(
                        navn = "N".repeat(76),
                        adresselinje1 = "Gateveien",
                        adresselinje2 = "",
                        postnummer = "0661",
                        poststed = "Oslo",
                        landkode = "NO",
                    ),
                    mottakere[1].copy(
                        navn = "Utenlandsk bruker",
                        adresselinje1 = "Utenlandsk gate",
                        landkode = "SE",
                    ),
                )
            val trimmetDto = brevMedMottakere(trimmedeMottakere)
            klargjørUtsending(trimmetDto)

            // Act
            brevController.sendBrevPåFagsak(fagsak.id, dto)

            // Assert
            verify(exactly = 1) { brevService.leggTilEnhet(fagsak.id, trimmetDto) }
            verify(exactly = 1) { brevService.sendBrev(fagsak = fagsak, manueltBrevDto = trimmetDto) }
        }

        @Test
        fun `skal kontrollere tilgang til fagsak før tomt mottakernavn valideres`() {
            // Arrange
            val avvisning = RolleTilgangskontrollFeil("Mangler tilgang til fagsaken")
            every {
                tilgangService.validerTilgangTilHandlingOgFagsak(fagsak.id, AuditLoggerEvent.UPDATE, BehandlerRolle.SAKSBEHANDLER, "sende brev")
            } throws avvisning
            val dto = brevMedMottakere(listOf(norskMottaker().copy(navn = "")))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }.isSameAs(avvisning)
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        @Test
        fun `skal kontrollere tilgang til personen før tomt mottakernavn valideres`() {
            // Arrange
            val avvisning = RolleTilgangskontrollFeil("Mangler tilgang til mottakeren")
            every {
                tilgangService.validerTilgangTilHandlingOgPersoner(listOf(mottakerIdent), AuditLoggerEvent.UPDATE, BehandlerRolle.SAKSBEHANDLER, "sende brev")
            } throws avvisning
            val dto = brevMedMottakere(listOf(norskMottaker().copy(navn = "")))

            // Act & Assert
            assertThatThrownBy { brevController.sendBrevPåFagsak(fagsak.id, dto) }.isSameAs(avvisning)
            verify(exactly = 0) { brevService.sendBrev(any(), any(), any()) }
        }

        private fun norskMottaker() = lagBrevmottakerDto(type = MottakerType.FULLMEKTIG, landkode = "NO")

        private fun brevMedMottakere(mottakere: List<BrevmottakerDto>) = manueltBrevDto.copy(manuelleBrevmottakere = mottakere)

        private fun klargjørUtsending(dto: ManueltBrevDto) {
            every { brevService.leggTilEnhet(fagsak.id, dto) } returns dto
            justRun { brevService.sendBrev(fagsak = fagsak, manueltBrevDto = dto) }
        }
    }
}
