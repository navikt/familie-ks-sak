package no.nav.familie.ks.sak.kjerne.brev.mottaker

import no.nav.familie.ks.sak.api.dto.BrevmottakerDto
import no.nav.familie.ks.sak.common.exception.FunksjonellFeil

object BrevmottakerRegistreringValidering {
    private const val MAKS_LENGDE_NAVN_OG_ADRESSE = 80
    private const val MAKS_LENGDE_POSTNUMMER = 10
    private const val MAKS_LENGDE_POSTSTED = 50

    fun validerFelter(brevmottaker: BrevmottakerDto) {
        if (brevmottaker.navn.isBlank() || brevmottaker.navn.length > MAKS_LENGDE_NAVN_OG_ADRESSE) {
            throw FunksjonellFeil("Navn må fylles ut og kan ikke være lengre enn 80 tegn.")
        }
        if (brevmottaker.adresselinje1.isBlank() || brevmottaker.adresselinje1.length > MAKS_LENGDE_NAVN_OG_ADRESSE) {
            throw FunksjonellFeil("Adresselinje 1 må fylles ut og kan ikke være lengre enn 80 tegn.")
        }
        if ((brevmottaker.adresselinje2?.length ?: 0) > MAKS_LENGDE_NAVN_OG_ADRESSE) {
            throw FunksjonellFeil("Adresselinje 2 kan ikke være lengre enn 80 tegn.")
        }
        // XU er «Flyktning» i landlisten, ikke et konkret land for postadressen.
        val landkode = brevmottaker.landkode.uppercase()
        if (
            landkode.isBlank() ||
            brevmottaker.landkode.length != 2 ||
            landkode.length != 2 ||
            landkode.trim().length != 2 ||
            landkode == "XU"
        ) {
            throw FunksjonellFeil("Landkode må bestå av to tegn og kan ikke være XU.")
        }
        if (brevmottaker.type == MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE && landkode == "NO") {
            throw FunksjonellFeil("Bruker med utenlandsk adresse kan ikke ha norsk landkode.")
        }

        if (landkode == "NO") {
            if (brevmottaker.postnummer.isBlank() || brevmottaker.postnummer.length > MAKS_LENGDE_POSTNUMMER) {
                throw FunksjonellFeil("Postnummer må fylles ut og kan ikke være lengre enn 10 tegn.")
            }
            if (brevmottaker.poststed.isBlank() || brevmottaker.poststed.length > MAKS_LENGDE_POSTSTED) {
                throw FunksjonellFeil("Poststed må fylles ut og kan ikke være lengre enn 50 tegn.")
            }
        } else if (brevmottaker.postnummer.isNotEmpty() || brevmottaker.poststed.isNotEmpty()) {
            throw FunksjonellFeil("Postnummer og poststed kan ikke fylles ut for utenlandske adresser.")
        }
    }

    fun validerMottakerkombinasjon(
        mottakertyper: List<MottakerType>,
        tillatDødsbo: Boolean,
    ) {
        if (mottakertyper.size > 2) {
            throw FunksjonellFeil("Det kan maksimalt registreres to brevmottakere.")
        }
        if (mottakertyper.distinct().size != mottakertyper.size) {
            throw FunksjonellFeil("Samme mottakertype kan ikke registreres flere ganger.")
        }
        if (MottakerType.DØDSBO in mottakertyper) {
            if (!tillatDødsbo) {
                throw FunksjonellFeil("Dødsbo kan ikke registreres som brevmottaker på fagsak.")
            }
            if (mottakertyper.size != 1) {
                throw FunksjonellFeil("Dødsbo kan ikke kombineres med andre brevmottakere.")
            }
            return
        }
        if (mottakertyper.size <= 1) return

        val gyldigKombinasjon =
            MottakerType.BRUKER_MED_UTENLANDSK_ADRESSE in mottakertyper &&
                (MottakerType.FULLMEKTIG in mottakertyper || MottakerType.VERGE in mottakertyper)
        if (!gyldigKombinasjon) {
            throw FunksjonellFeil("Fullmektig og verge kan ikke registreres samtidig.")
        }
    }

    fun validerFagsakMottakere(brevmottakere: List<BrevmottakerDto>) {
        brevmottakere.forEach(::validerFelter)
        validerMottakerkombinasjon(brevmottakere.map { it.type }, tillatDødsbo = false)
    }
}
