package ma.enset.bot;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Déroulement du dialogue. Rien n'est envoyé au service crédit avant le "OUI" du client :
 * une conversation interrompue ne laisse donc aucune demande.
 */
@Component
public class Conversations {
    static final String AIDE = """
            Commandes disponibles :
            /credit - déposer une demande de crédit
            /demandes - suivre mes demandes
            /statut REFERENCE - suivre une seule demande
            /annuler - abandonner la saisie en cours""";

    /** montant puis dureeMois restent null tant qu'ils n'ont pas été saisis. */
    private record Brouillon(BigDecimal montant, Integer dureeMois) {
    }

    private final Map<Long, Brouillon> brouillons = new ConcurrentHashMap<>();
    private final OutilsCredit outils;

    public Conversations(OutilsCredit outils) {
        this.outils = outils;
    }

    public String repondre(long chatId, String message) {
        String texte = message.trim();
        String[] mots = texte.split("\\s+", 2);
        // Une commande annule toujours la saisie en cours
        if (texte.startsWith("/")) {
            boolean enCours = brouillons.remove(chatId) != null;
            return switch (mots[0].toLowerCase(Locale.ROOT)) {
                case "/start" -> demarrer(chatId, mots.length > 1 ? mots[1] : null);
                case "/credit" -> {
                    brouillons.put(chatId, new Brouillon(null, null));
                    yield "Quel montant souhaitez-vous emprunter ? (de 1000 à 1000000 DH)";
                }
                case "/demandes" -> suivre(chatId);
                case "/statut" -> suivreUne(chatId, mots.length > 1 ? mots[1] : null);
                case "/annuler" -> enCours ? "Saisie abandonnée. Aucune demande n'a été créée." : "Aucune saisie en cours.";
                default -> AIDE;
            };
        }
        Brouillon b = brouillons.get(chatId);
        if (b == null) return AIDE;
        if (b.montant() == null) return saisirMontant(chatId, texte);
        if (b.dureeMois() == null) return saisirDuree(chatId, b, texte);
        return confirmer(chatId, b, texte);
    }

    private String demarrer(long chatId, String code) {
        if (code == null) {
            return "Bienvenue chez E-Bank. Pour associer votre compte, connectez-vous à l'application web, "
                    + "cliquez sur « Associer Telegram », puis envoyez ici : /start VOTRE_CODE\n\n" + AIDE;
        }
        var r = outils.associer(code, chatId);
        return r.succes() ? "Compte associé à " + r.message() + ".\n\n" + AIDE : r.message();
    }

    private String saisirMontant(long chatId, String texte) {
        try {
            BigDecimal montant = new BigDecimal(texte.replaceAll("[\\s\\u00A0\\u202F]", "").replace(',', '.'));
            if (montant.compareTo(new BigDecimal(1000)) >= 0 && montant.compareTo(new BigDecimal(1000000)) <= 0
                    && montant.stripTrailingZeros().scale() <= 2) {
                brouillons.put(chatId, new Brouillon(montant, null));
                return "Sur combien de mois ? (de 6 à 300)";
            }
        } catch (NumberFormatException e) {
            // message commun ci-dessous
        }
        return "Montant invalide. Indiquez un nombre entre 1000 et 1000000, par exemple 50000.";
    }

    private String saisirDuree(long chatId, Brouillon b, String texte) {
        if (texte.matches("\\d{1,3}") && Integer.parseInt(texte) >= 6 && Integer.parseInt(texte) <= 300) {
            int duree = Integer.parseInt(texte);
            brouillons.put(chatId, new Brouillon(b.montant(), duree));
            return "Récapitulatif de votre demande :\n- Montant : " + b.montant().toPlainString() + " DH\n- Durée : " + duree
                    + " mois\n\nRépondez OUI pour confirmer ou NON pour abandonner.";
        }
        return "Durée invalide. Indiquez un nombre de mois entre 6 et 300, par exemple 24.";
    }

    private String confirmer(long chatId, Brouillon b, String texte) {
        if (texte.equalsIgnoreCase("non")) {
            brouillons.remove(chatId);
            return "Demande abandonnée. Rien n'a été enregistré.";
        }
        if (!texte.equalsIgnoreCase("oui")) {
            return "Répondez OUI pour confirmer ou NON pour abandonner.";
        }
        // Retiré avant l'appel : un second OUI ne peut pas déposer deux fois
        if (!brouillons.remove(chatId, b)) return AIDE;
        var r = outils.deposer(chatId, b.montant(), b.dureeMois());
        return r.succes() ? "Demande enregistrée.\nRéférence : " + r.message() + "\nStatut : En attente"
                : r.message() + "\nAvant de recommencer, vérifiez avec /demandes que rien n'a été enregistré.";
    }

    private String suivre(long chatId) {
        var r = outils.suivre(chatId);
        if (!r.succes()) return r.message();
        if (r.demandes().isEmpty()) return "Vous n'avez aucune demande.";
        StringBuilder s = new StringBuilder("Vos dernières demandes :");
        r.demandes().stream().limit(10).forEach(d -> s.append("\n\n").append(decrire(d)));
        return s.toString();
    }

    /** La liste ne contient que les demandes du client associé : celles des autres restent introuvables. */
    private String suivreUne(long chatId, String reference) {
        if (reference == null) return "Indiquez la référence, par exemple : /statut CR-2026-1A2B3C4D";
        var r = outils.suivre(chatId);
        if (!r.succes()) return r.message();
        return r.demandes().stream().filter(d -> d.reference().equalsIgnoreCase(reference)).findFirst()
                .map(Conversations::decrire)
                .orElse("Aucune de vos demandes ne porte cette référence. Consultez la liste avec /demandes.");
    }

    private static String decrire(OutilsCredit.Demande d) {
        String statut = switch (d.statut()) {
            case "ACCEPTEE" -> "Acceptée";
            case "REFUSEE" -> "Refusée";
            default -> "En attente";
        };
        return d.reference() + "\n" + d.montant().toPlainString() + " DH sur " + d.dureeMois() + " mois\nStatut : " + statut
                + (d.motif() == null ? "" : "\nMotif : " + d.motif());
    }
}
