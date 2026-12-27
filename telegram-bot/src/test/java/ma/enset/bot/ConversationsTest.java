package ma.enset.bot;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationsTest {
    final List<String> depots = new ArrayList<>();
    boolean panne = false;
    final Conversations c = new Conversations(new OutilsCredit() {
        public Reponse associer(String code, long chatId) {
            return new Reponse(code.equals("BON"), code.equals("BON") ? "client1" : "Code invalide ou expiré", List.of());
        }

        public Reponse deposer(long chatId, BigDecimal montant, int dureeMois) {
            if (panne) return new Reponse(false, "Service indisponible.", List.of());
            depots.add(chatId + ":" + montant + ":" + dureeMois);
            return new Reponse(true, "CR-1", List.of());
        }

        public Reponse suivre(long chatId) {
            return new Reponse(true, "", List.of(new Demande("CR-1", new BigDecimal("5000.00"), 12, "REFUSEE", "non")));
        }
    });

    String dire(String... messages) {
        String r = "";
        for (String m : messages) r = c.repondre(7, m);
        return r;
    }

    @Test
    void depotSeulementApresOui() {
        assertThat(dire("/credit", "50 000", "24")).contains("50000 DH", "24 mois", "OUI");
        assertThat(dire("peut-être")).contains("OUI");
        assertThat(depots).isEmpty();
        assertThat(dire("oui")).contains("CR-1");
        dire("oui");
        assertThat(depots).containsExactly("7:50000:24");
    }

    @Test
    void interruptionSansDepot() {
        dire("/credit", "50000", "24", "non", "oui");
        dire("/credit", "50000", "24", "/annuler", "oui");
        dire("/credit", "50000", "24", "/demandes", "oui");
        assertThat(depots).isEmpty();
    }

    @Test
    void saisiesInvalidesRedemandees() {
        assertThat(dire("/credit", "abc")).contains("Montant invalide");
        assertThat(dire("10")).contains("Montant invalide");
        assertThat(dire("5000,50", "2")).contains("Durée invalide");
        assertThat(dire("12")).contains("5000.50 DH");
    }

    @Test
    void conversationsIndependantes() {
        dire("/credit", "50000", "24");
        c.repondre(8, "oui");
        assertThat(depots).isEmpty();
    }

    @Test
    void statutDUneSeuleDemande() {
        assertThat(dire("/statut cr-1")).contains("CR-1", "5000.00 DH", "Refusée", "non");
        assertThat(dire("/statut CR-2")).contains("Aucune de vos demandes");
        assertThat(dire("/statut")).contains("Indiquez la référence");
    }

    @Test
    void associationSuiviEtPanne() {
        assertThat(dire("/start BON")).contains("client1");
        assertThat(dire("/start FAUX")).contains("invalide");
        assertThat(dire("/demandes")).contains("CR-1", "Refusée", "non");
        panne = true;
        assertThat(dire("/credit", "50000", "24", "oui")).contains("indisponible", "/demandes");
    }
}
