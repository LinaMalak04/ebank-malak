# discovery-service

Annuaire **Eureka** (port 8761). Les services s'y enregistrent et la Gateway y trouve leur adresse. C'est le premier service à démarrer.

![Services enregistrés](../docs/captures/15-eureka.png)

## Lancement

Depuis la racine du projet, après `.\mvnw.cmd package` :

```powershell
java -jar discovery-service\target\discovery-service-1.0.0.jar
```

Tableau de bord : http://localhost:8761

[Retour au README principal](../README.md)
