# Kafka et notifications

## Rôle

- `credit-service` publie un événement à chaque dépôt et à chaque décision, après l'enregistrement en base.
- Topic : `credit-events`, 3 partitions. La clé est la référence de la demande.
- `notification-service` (port `8082`) lit les décisions et crée une notification pour le client. L'identifiant de l'événement évite les doublons.
- Si `notification-service` est arrêté, Kafka garde les événements. Ils sont traités au redémarrage.

Format des messages : [contrats.md](contrats.md). Exemples réels : [evenements-kafka.txt](captures/evenements-kafka.txt).

## Démarrer Kafka avec Docker

```powershell
docker compose up -d kafka
```

Lire les événements :

```powershell
docker exec ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --property print.key=true
```

## Démarrer Kafka sous Windows, sans Docker

Télécharger [Kafka 3.9](https://kafka.apache.org/downloads) (version binaire) et l'extraire, par exemple dans `C:\kafka`. Lancer ensuite les commandes depuis la racine du projet, avec Java 21.

Indiquer le dossier de Kafka, dans chaque nouveau terminal :

```powershell
$env:KAFKA_HOME = "C:\kafka"
```

Préparer le dossier de données, la première fois seulement :

```powershell
$id = java -cp "$env:KAFKA_HOME\libs\*" kafka.tools.StorageTool random-uuid
java -cp "$env:KAFKA_HOME\libs\*" kafka.tools.StorageTool format -t $id -c kafka\server.properties
```

Démarrer le broker sur `localhost:9092` et laisser ce terminal ouvert (il affiche seulement un avertissement `log4j`, c'est normal) :

```powershell
java -cp "$env:KAFKA_HOME\libs\*" kafka.Kafka kafka\server.properties
```

### Lire les événements

Dans un autre terminal, une fois `credit-service` démarré :

```powershell
java -cp "$env:KAFKA_HOME\libs\*" org.apache.kafka.tools.consumer.ConsoleConsumer --bootstrap-server localhost:9092 --topic credit-events --from-beginning --property print.key=true
```
