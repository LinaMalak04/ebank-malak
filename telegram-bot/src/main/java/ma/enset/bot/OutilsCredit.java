package ma.enset.bot;

import java.math.BigDecimal;
import java.util.List;

public interface OutilsCredit {
    record Demande(String reference, BigDecimal montant, int dureeMois, String statut, String motif) {
    }

    record Reponse(boolean succes, String message, List<Demande> demandes) {
    }

    Reponse associer(String code, long chatId);

    Reponse deposer(long chatId, BigDecimal montant, int dureeMois);

    Reponse suivre(long chatId);
}
