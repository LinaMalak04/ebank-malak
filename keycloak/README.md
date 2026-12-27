# Keycloak

`ebank-realm.json` contient toute la configuration : rôles, applications et comptes de démonstration.

## Avec Docker

Depuis la racine du projet, le realm est importé automatiquement :

```powershell
docker compose up -d keycloak
```

Console : http://localhost:8180 (`admin` / `admin`, compte de démonstration).

## Sans Docker

Copier ce fichier dans `data/import` de Keycloak, puis, depuis le dossier de Keycloak :

```powershell
bin\kc.bat start-dev --http-port=8180 --import-realm
```

## Contenu du realm

**Rôles** : `CLIENT`, `CONSEILLER` et `BOT`

![Rôles](../docs/captures/16-keycloak-roles.png)

**Applications** : `ebank-angular` (publique, PKCE) et `ebank-mcp` (confidentielle)

![Applications](../docs/captures/17-keycloak-clients.png)

**Comptes** : `client1`, `client2` et `conseiller1` (données fictives)

![Comptes](../docs/captures/18-keycloak-utilisateurs.png)

Les mots de passe et le secret fournis sont des valeurs de démonstration, à ne pas utiliser ailleurs.

[Retour au README principal](../README.md)
