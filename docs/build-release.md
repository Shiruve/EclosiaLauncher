# Livraison Eclosia

La publication utilise `.github/workflows/eclosia-release.yml` : tag a0.0.1-XX,
validation du numéro, tests JVM de régression et de mise à jour, APK ARM64 signé
avec la clé persistante, sommes SHA-256, publication GitHub seulement si tout passe.

Les builds QA x86 et AndroidTest sont réservés aux pull requests et au lancement
manuel de Eclosia checks. Un push de livraison sur main ne déclenche plus en parallèle
une deuxième compilation debug. Les tests Android sur appareil restent une étape
séparée pour les modifications d’interface ; ils ne sont pas exécutés par la pipeline
de publication actuelle. Ne pas les annoncer réussis sans preuve.

Après le lancement demandé, ouvrir le job de publication et arrêter le travail.
L’utilisateur revient une fois le job terminé. Aucun polling automatique.
