# Eclosia a0.0.1-10 — correction de l’installation

Corrige le refus d’installation en mise à jour de l’ancienne base Argosy. L’APK a08 publié portait le numéro Android interne 3000008 ; l’a09 utilisait 9, ce qui constituait une rétrogradation. L’a10 utilise 3000010, avec la même identité et la même clé de signature Eclosia. La pipeline vérifie désormais cette continuité avant publication.

L’installation doit pouvoir se faire par l’updater ou en ouvrant l’APK, sans désinstaller Eclosia. L’ancienne base reste sur `main` et `legacy/argosy-a0.0.1-08`.

Corrige également la libération de l’écran secondaire lorsqu’Eclosia perd le rôle d’accueil Android : fermeture du panneau et désactivation de son entrée SECONDARY_HOME, sans restauration automatique en arrière-plan. La fermeture de l’activité principale nettoie aussi sa tâche secondaire. Ce correctif concerne Eclosia, pas l’APK officiel NeoStation installé séparément. Validation sur Thor encore nécessaire.

Conserve l’accueil inspiré de Cocoon, la bibliothèque prévue en bas et le hero/fiche en haut, RomM et les intégrations Peanuts/JoiPlay de la nouvelle branche. Le changement de base ne migre toujours pas les réglages Argosy vers NeoStation. Aucune installation automatique sur la console. Deux écrans, lancement/sauvegardes Peanuts-RomM et raccourcis JoiPlay restent à valider sur matériel.

La suppression locale conserve sauvegardes et serveur ; les packs privés Peanuts ne sont pas désinstallés par Eclosia. Les anciens raccourcis INSTALL_SHORTCUT ne sont pas pris en charge. La reproduction complète de Cocoon n’est pas attestée.
