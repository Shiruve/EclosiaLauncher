# Eclosia Launcher — base NeoStation

Frontend Android personnel pour AYN Thor, dérivé de [NeoStation](https://github.com/misobadev/neostation-frontend), sous GPL-3.0. Nouvelle branche : `eclosia-neostation`. Le code amont importé correspond à `33adeea64443df7b88f8eae9a4bacfed5ae3663c`.

L’ancienne base Argosy est conservée sur `main` et `legacy/argosy-a0.0.1-08`. Cette branche remplace le contenu du frontend, sans effacer ces références. Les instructions et crédits amont restent dans [README.neostation.md](README.neostation.md) et [LICENSE.md](LICENSE.md).

## Version actuelle : a0.0.1-10

L’a10 corrige le refus de mise à jour depuis Argosy : le numéro Android publié de l’a08 était 3000008, et l’a09 l’avait abaissé à 9. Le numéro interne reprend désormais la formule `3000000 + build`, soit 3000010 pour l’a10. La signature Eclosia reste identique ; aucune désinstallation n’est nécessaire pour cette correction. Les fonctionnalités ci-dessous ont été introduites avec la nouvelle base a09.

- Accueil sombre et pointillé, police Nunito, coins lumineux, icônes et heroes du thème Shiru, sans cadre ajouté autour des illustrations.
- Grille horizontale de trois lignes, réglable de deux à six. Dossiers par plateforme, jeux et raccourcis dans les mêmes vues.
- Sur une console compatible, première configuration orientée bibliothèque en bas et présentation en haut, en utilisant l’inversion des moteurs NeoStation. Le réglage utilisateur reste ensuite conservé. En écran unique, la fiche s’ouvre sur le même écran.
- Sélection et fiche partagées entre moteurs : les actions du haut sont reçues par la bibliothèque du bas. Une commande d’une ancienne sélection est ignorée ; les actions ne se rejouent pas sur notification répétée.
- RomM rejoint la bibliothèque, avec pagination, téléchargement depuis la fiche et conservation du serveur. L’accès séparé à RomM reste utile pour configurer la connexion.
- Builds Peanuts .nup et .nutshell : lancement par le système NeoStation prévu pour ces formats. Priorité au build lors d’une association connue. Identification par title_id/entrée .nutshell ; association manuelle quand l’identifiant manque, sans rapprochement approximatif par nom.
- Raccourcis Android modernes, dont JoiPlay et Peanuts : ajout avec confirmation, icônes conservées, mise à jour par identité et lancement Android. Un raccourci Peanuts ne prouve pas que le pack est compilé.
- Choix d’un dossier de builds, fond importable, icône/bannière/logo remplaçables. Les images importées sont copiées dans le stockage de l’application et restent prioritaires sur le fournisseur.
- Les fanarts et logos ScreenScraper fournis par RomM sont chargés selon leur type. Aucune capture n’est automatiquement promue en bannière.
- Retrait d’un raccourci, suppression d’un fichier de build accessible ou d’une copie ROM simple liée à RomM, avec confirmation. Les sauvegardes et les fichiers du serveur restent conservés. Les packs privés Peanuts et les jeux stockés sous forme de dossiers restent gérés dans leurs applications/réglages dédiés.
- Mises à jour depuis les Releases Eclosia, avec numérotation a0.0.1-XX et clé de signature Eclosia persistante.

## Installation et limites

L’application garde `fr.eclosia.launcher` pour mettre à jour Eclosia ; elle ne remplace pas l’application NeoStation officielle. Elle remplace l’APK Eclosia installé lors d’une installation, et ne constitue pas une seconde application Eclosia indépendante. **La migration des réglages et de la base Argosy vers NeoStation n’est pas implémentée.** Aucune installation ni migration automatique sur la Thor n’est effectuée par ce changement de branche.

Choisir Eclosia comme accueil Android est nécessaire pour recevoir les raccourcis. Les raccourcis ajoutés dans Cocoon/NeoStation ne sont pas récupérés automatiquement : les recréer depuis JoiPlay ou Peanuts. Le mécanisme Android moderne `requestPinShortcut` est pris en charge ; les anciens broadcasts INSTALL_SHORTCUT ne le sont pas.

Le stockage des sauvegardes et les intégrations héritées de NeoStation restent présents. La synchronisation réelle Peanuts/RomM, les sessions lancées par raccourci et l’ergonomie à deux écrans doivent être vérifiées sur la Thor. Ne pas annoncer une reproduction Cocoon à 90 % sur la seule présence de ces composants : réglages, animations, dock personnalisable et parcours secondaires restent différents.

## Vérification

SDK épinglé par `.fvmrc`. Voir [README.neostation.md](README.neostation.md) pour les dépendances natives. Contrôles : `dart format`, `flutter analyze`, tests Flutter hors réseau. Les tests Eclosia couvrent fusion/dédoublonnage, priorité au build, association manuelle, marqueurs natifs et ordre des mises à jour.

La pipeline de cette branche produit un APK Android ARM64, vérifie applicationId/version/certificat, puis publie APK et SHA-256 seulement si les contrôles passent. Après lancement, ouvrir le job et laisser l’utilisateur signaler sa fin ; aucune surveillance périodique.
