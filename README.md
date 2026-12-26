# WattShift

**Java 21 · Spring Boot · Programmation dynamique**

À quelle heure lancer un entraînement de modèle si le serveur doit aussi terminer une sauvegarde et une indexation ? WattShift calcule deux plannings réalisables et compare leurs émissions estimées, heure par heure.

![Comparaison des horaires de trois tâches et de leurs émissions simulées](docs/apercu.png)

## Essayer en local

Avec un JDK 21 et Maven 3.9 ou supérieur, exécutez ces commandes à la racine du dépôt.

```sh
mvn clean verify
java -jar target/wattshift-1.0.0.jar
```

Ouvrez [localhost:8080](http://localhost:8080). Dans **Pic solaire**, repérez les tâches du planning de référence en vert foncé et les horaires optimisés en vert clair. Passez à **Réseau stable** pour vérifier que le gain tombe à zéro. Les trois profils sont fictifs.

## Comment le calcul fonctionne

Le serveur exécute une tâche à la fois, sans interruption. Chaque tâche possède une puissance constante, une durée entière, une heure de disponibilité et une échéance. Le planificateur peut attendre une heure ou lancer une tâche admissible.

- Le planning **au plus tôt** minimise la somme des heures de fin.
- Le planning **optimisé** minimise la somme des émissions. Pour une heure, la puissance en watts multipliée par l’intensité en g CO₂e/kWh donne directement la masse en milligrammes.

[Planner.java](src/main/java/dev/mkhachni/wattshift/Planner.java) mémorise le meilleur coût pour chaque couple formé de l’heure et de l’ensemble des tâches déjà exécutées. Les sommes préfixées permettent de calculer le coût d’un créneau en temps constant. Pour H heures et N tâches, le calcul prend O(H × N × 2ᴺ) en temps et O(H × 2ᴺ) en mémoire. L’API limite donc la demande à 48 heures et 10 tâches.

## Utiliser l’API

Envoyez ce corps JSON à `POST /api/plan` avec `Content-Type: application/json`. Les heures commencent à zéro et la borne de fin est exclue.

```json
{
  "intensity": [500, 10, 100],
  "jobs": [
    {"name":"Index", "hours":1, "watts":100, "earliest":0, "deadline":3},
    {"name":"IA", "hours":1, "watts":2000, "earliest":0, "deadline":3}
  ]
}
```

Le résultat contient `early` (70 000 mg) et `optimized` (30 000 mg), chacun avec une liste `slots` et un total `milligrams`. Le calcul réserve l’heure 1 à la tâche IA. Une saisie invalide produit un statut 400. Des contraintes incompatibles produisent un statut 422.

## Validation et limites

Les [tests JUnit](src/test/java/dev/mkhachni/wattshift/PlannerTest.java) comparent notamment le résultat à une énumération exhaustive sur 100 prévisions reproductibles. GitHub Actions exécute `mvn verify` à chaque contribution.

Le modèle ignore la consommation au repos et les variations de puissance en cours de tâche. Les résultats dépendent des hypothèses de la simulation. L’application ne déclenche aucune tâche réelle.
