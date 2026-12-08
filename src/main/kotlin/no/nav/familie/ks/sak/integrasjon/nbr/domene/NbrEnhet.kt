package no.nav.familie.ks.sak.integrasjon.nbr.domene

import com.fasterxml.jackson.annotation.JsonProperty

private const val RELASJONSTYPE_ADMINISTRATIV_STRUKTUR = "10"

data class NbrEnhet(
    @param:JsonProperty("Organisasjonsnummer")
    val organisasjonsnummer: String,
    @param:JsonProperty("Navn")
    val navn: String,
    @param:JsonProperty("ErAktiv")
    val erAktiv: Boolean,
    @param:JsonProperty("ForeldreRelasjoner")
    val foreldreRelasjoner: List<NbrRelasjon>? = null,
)

/**
 * Finner organisasjonsnummeret til bydelen i Oslo som barnehagen hører til.
 *
 * Både kommunale og private barnehager peker på bydelen med relasjonstypen «Administrativ struktur».
 * Returnerer null hvis enheten ikke har nøyaktig én bydel.
 */
fun NbrEnhet.finnBydelOrganisasjonsnummer(): String? =
    foreldreRelasjoner
        .orEmpty()
        .filter { it.relasjonstype.id == RELASJONSTYPE_ADMINISTRATIV_STRUKTUR }
        .mapNotNull { OsloBydel.fraOrganisasjonsnummer(it.enhet.organisasjonsnummer) }
        .distinct()
        .singleOrNull()
        ?.organisasjonsnummer

data class NbrRelasjon(
    @param:JsonProperty("Enhet")
    val enhet: NbrRelatertEnhet,
    @param:JsonProperty("Relasjonstype")
    val relasjonstype: NbrRelasjonstype,
)

data class NbrRelatertEnhet(
    @param:JsonProperty("Organisasjonsnummer")
    val organisasjonsnummer: String,
    @param:JsonProperty("Navn")
    val navn: String,
)

data class NbrRelasjonstype(
    @param:JsonProperty("Id")
    val id: String,
    @param:JsonProperty("Navn")
    val navn: String,
)
