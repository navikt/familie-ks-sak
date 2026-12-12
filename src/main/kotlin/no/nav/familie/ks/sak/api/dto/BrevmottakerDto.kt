package no.nav.familie.ks.sak.api.dto

import no.nav.familie.ks.sak.kjerne.brev.mottaker.BrevmottakerDb
import no.nav.familie.ks.sak.kjerne.brev.mottaker.BrevmottakerRegistreringValidering
import no.nav.familie.ks.sak.kjerne.brev.mottaker.MottakerType

data class BrevmottakerDto(
    val id: Long?,
    val type: MottakerType,
    val navn: String,
    val adresselinje1: String,
    val adresselinje2: String? = "",
    val postnummer: String,
    val poststed: String,
    val landkode: String,
) {
    fun tilDomene(behandlingId: Long): BrevmottakerDb {
        BrevmottakerRegistreringValidering.validerFelter(this)
        val trimmetMottaker = medTrimmedeFelter()

        return BrevmottakerDb(
            behandlingId = behandlingId,
            type = type,
            navn = trimmetMottaker.navn,
            adresselinje1 = trimmetMottaker.adresselinje1,
            adresselinje2 = trimmetMottaker.adresselinje2,
            postnummer = trimmetMottaker.postnummer,
            poststed = trimmetMottaker.poststed,
            landkode = trimmetMottaker.landkode,
        )
    }

    fun medTrimmedeFelter(): BrevmottakerDto =
        copy(
            navn = navn.trim(),
            adresselinje1 = adresselinje1.trim(),
            adresselinje2 = adresselinje2?.trim(),
            postnummer = postnummer.trim(),
            poststed = poststed.trim(),
            landkode = landkode.trim().uppercase(),
        )

    companion object {
        fun fra(brevmottaker: BrevmottakerDb) =
            BrevmottakerDto(
                id = brevmottaker.id,
                type = brevmottaker.type,
                navn = brevmottaker.navn,
                adresselinje1 = brevmottaker.adresselinje1,
                adresselinje2 = brevmottaker.adresselinje2,
                postnummer = brevmottaker.postnummer,
                poststed = brevmottaker.poststed,
                landkode = brevmottaker.landkode,
            )
    }
}

fun BrevmottakerDto.harGyldigAdresse(): Boolean =
    if (landkode == "NO") {
        navn.isNotEmpty() &&
            adresselinje1.isNotEmpty() &&
            postnummer.isNotEmpty() &&
            poststed.isNotEmpty()
    } else {
        // Utenlandske manuelle brevmottakere skal ha postnummer og poststed satt i adresselinjene
        navn.isNotEmpty() &&
            adresselinje1.isNotEmpty() &&
            postnummer.isEmpty() &&
            poststed.isEmpty()
    }
