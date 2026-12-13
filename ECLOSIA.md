# Eclosia Launcher

Frontend Android personnel, dérivé d’Argosy Launcher (GPL-3.0).
Le code Kotlin conserve le namespace amont ; l’application installée utilise
`fr.eclosia.launcher` et peut cohabiter avec Argosy.

## Direction retenue

- Navigation inspirée de Cocoon : dossiers par plateformes, puis jeux.
- Une seule bibliothèque pour les jeux locaux et RomM.
- Un clic ouvre une fiche de jeu : Jouer/Télécharger, détails, achievements.
- Suppression de la copie locale uniquement pour les jeux liés à RomM ;
  conservation du serveur et des sauvegardes.
- Raccourcis Peanuts Native, DroidDeck et JoiPlay.
- Stockage et sauvegardes Peanuts Native avec RomM.
- Double écran adapté à la console de l’utilisateur.

## Changements de a0.0.1-07

Raccourcis Android modernes avec confirmation, dossier JoiPlay, rapprochement Peanuts
par identifiant avec les entrées RomM, priorité au build natif sauf choix propre au jeu.
Badge NATIF et suppression confirmée des fichiers .nup/.nutshell accessibles ; les packs
privés restent gérés depuis Peanuts. Menu latéral et contextuel, quatre tris persistants,
réglage direct des lignes. Corrige également la compilation ScreenScraper de a06.

L’objectif de reproduction Cocoon à 90 % reste ouvert : voir
`docs/cocoon-coverage.md` pour les écarts et les parcours de validation physique.

## Changements de a0.0.1-06 (compilation échouée, inclus dans a07)

Correctif Artwork des six onglets et vérification ScreenScraper via ssuserInfos.php.
Premiers ajustements visuels depuis le relevé Cocoon : Nunito libre, coins lumineux,
dock circulaire et retour dans les dossiers. Le fond configurable du thème est utilisé
par la bibliothèque. Les polices personnalisées restent prioritaires.
La reproduction complète des menus et réglages n’est pas achevée ; voir
`docs/cocoon-observation.md`. Aucun APK modifié de Cocoon ni clé de développeur
Cocoon n’est utilisé. Connexion réelle ScreenScraper et affichage a06 à valider.

## Changements de a0.0.1-05

Trois lignes par défaut, appliquées une fois à cette mise à jour et toujours
configurables. L1/R1 parcourt les sept entrées du dock ; A ouvre notamment
Rechercher, Téléchargements et Réglages. Les quatre premières entrées changent
aussi la section de bibliothèque.

Avec deux écrans actifs, choisir un jeu ouvre une navigation de fiche indépendante
sur le panneau de présentation. La bibliothèque reste sur le panneau de contrôle.
La manette est dirigée vers la fiche tant qu'elle est ouverte ; Retour ferme sa
navigation. L'écran unique conserve la navigation habituelle.

La ressource PS3 originale du thème Shiru est incluse. Le logo distant peut
remplacer le titre dans la fiche. Une capture provisoire ne doit plus masquer
une source de fond déjà connue ; le choix manuel reste prioritaire.

Fiche > Plus > Illustrations : jaquette, fond/hero, logo et toutes les faces de
boîte, avec import local et retour à l'image du fournisseur. Renommer et corriger
l'association de métadonnées utilisent les outils existants de la fiche.
Les sources existantes sont IGDB, RetroAchievements et libretro-thumbnails,
ainsi que SteamGridDB, ScreenScraper et LaunchBox via RomM. Une connexion ScreenScraper directe est également disponible dans Réglages >
Fournisseurs de métadonnées : identifiant/mot de passe développeur et compte
utilisateur, avec un test de connexion. Le sélecteur consulte directement l’API
à son ouverture et lors des recherches manuelles ; les résultats par titre
peuvent couvrir plusieurs versions, à contrôler avant de choisir une image.
Le fond utilise les fanarts, le logo les wheels ; les captures ne sont pas
proposées par ce fournisseur comme bannières. Aucun compte de test ni clé
empruntée n’est embarqué. Connexion réelle encore à vérifier avec les propres
identifiants ScreenScraper de l’utilisateur.

Validation physique du nouveau routage de fiche sur la Thor encore nécessaire.

## Changements de a0.0.1-04

L'accueil reprend le fond sombre, le pointillé et les icônes du thème Shiru
sans leur ajouter de cadre ou de masque. La sélection utilise quatre coins lumineux.
Le hero garde son cadrage complet et son logo est superposé au centre.
Le nombre de lignes est persistant et configurable de 2 à 6 dans Réglages > Interface.
Le changement s'applique à toutes les sections Eclosia, y compris Applications (L1/R1).

L'activation initiale des deux écrans lance désormais le compagnon après lecture
des préférences. Un ancien refus est réessayé une seule fois lors de cette mise
à jour, hors session de jeu. L'activité utilise son contexte pour identifier
son écran avant l'attachement de la fenêtre. Le profil Thor est réappliqué une fois.
Ne pas assimiler les tests émulés à une validation du firmware de la console personnelle.

## Changements de a0.0.1-03

Grille horizontale de quatre rangées. L1/R1 parcourt Plateformes, Tous les jeux,
Favoris et Applications ; le dock offre les mêmes destinations. Les applications
conservent leurs icônes, leur ordre, leur visibilité et leur cible d'écran.
La détection locale des jeux Android déclarés se fait automatiquement sans
attendre les métadonnées réseau. Les jeux sans catégorie restent ajoutables manuellement.

Le profil Thor à deux écrans internes est migré une seule fois : le petit écran
porte la navigation et le grand la présentation. Les dimensions physiques des
panneaux sont utilisées pour les distinguer. Les profils avec écran externe
et les changements manuels ultérieurs sont préservés.

Les entrées Peanuts `.nutshell` sont validées par leur contenu et leur identifiant,
puis rapprochées des jeux existants. La recherche porte sur les dossiers Switch
et le chemin Peanuts configurable des réglages de stockage. Peanuts doit être
sélectionné comme émulateur pour que ses builds soient jouables. Le contrôle
sur Thor et les sauvegardes RomM personnelles restent à valider sur l'appareil.

## État de a0.0.1-02

L’accueil et la bibliothèque standard utilisent une grille inspirée de Cocoon :
dossiers par plateformes, icônes arrondies, sélection violette, fond clair
pointillé, titre flottant et dock. Tous les jeux et Favoris réunissent les entrées
locales et RomM. Toucher un jeu ouvre sa fiche existante.
Les dossiers vides sont masqués ; aucun jeu de démonstration n’est ajouté aux données.

Les illustrations de 25 plateformes proviennent du thème Shiru fourni par
l’utilisateur et sont copiées sans modification. Une plateforme sans illustration
utilise une icône de dossier. Le logo vectoriel représente une tulipe blanche
sur violet avec un pointillé discret.

La sélection publie son bandeau sur l’écran compagnon via DualScreenManager.
Sur un écran unique suffisamment haut, ce bandeau est intégré à l’accueil.
La navigation tactile et manette partage les mêmes actions. L’apparence claire
et violette est appliquée une seule fois à la mise à jour ; les changements de
réglages ultérieurs restent possibles.

Les fiches de jeux utilisent des panneaux clairs arrondis. Les réglages, collections
avancées et bibliothèques filtrées conservent leurs composants Argosy. JoiPlay,
la restriction de suppression aux seuls jeux liés à RomM et la validation de la
synchronisation Peanuts Native restent à réaliser.
Ne pas considérer les sauvegardes comme validées avant un essai avec des copies
de test sur la console et le serveur personnel.

QuayPass (service tiers de proximité d’Argosy) est désactivé explicitement dans
Eclosia : navigation, réglages, inscription, rafraîchissement et service BLE.
Il est indépendant de RomM et de ses sauvegardes. Une build optant pour
`-PquayPassEnabled=true` conserve le contrôle obligatoire des clés publiques du
serveur ; aucune clé fictive ni désactivation de la vérification des signatures
n’est utilisée. Cette capacité n’a pas été testée sur console dans cette alpha.

## Builds par prompt

`version.properties` est la source de vérité. `build=1` donne `a0.0.1-01`.
Au début de la prochaine livraison demandée par un nouveau prompt :

```sh
python3 scripts/eclosia-version.py --next
```

Ne pas incrémenter pour les corrections et compilations internes au même prompt.
Le suffixe continue après 99 (100, 101...). Le `versionCode` Android comprend le
préfixe ABI hérité d’Argosy et le numéro de build. Conserver la même variante arm64.

## Signature et mises à jour

L’application lit uniquement les Releases de `Shiruve/EclosiaLauncher` pour ses
propres mises à jour. Les mises à jour des émulateurs gardent leurs sources amont.
Les alphas Eclosia sont des Releases ordinaires : pas besoin d’activer le canal
bêta hérité. Une mise à jour ouvre l’installateur Android, avec confirmation.

Pour une installation remplaçant la précédente, conserver le même applicationId,
la même clé de signature et un numéro de build supérieur. Ne jamais publier
d’APK signé avec une clé debug temporaire.

Secrets GitHub Actions requis : `ECLOSIA_KEYSTORE_B64`,
`ECLOSIA_STORE_PASSWORD`, `ECLOSIA_KEY_PASSWORD`, `ECLOSIA_KEY_ALIAS`.
La clé privée doit aussi être sauvegardée hors du dépôt par son propriétaire.
Les builds release sans `keystore.properties` restent non signés.

Sous Windows, avec JDK 21 et SDK Android configurés :

```powershell
./scripts/build-eclosia.ps1 -Tests
```

L’APK signé et son SHA-256 sont placés dans `dist/` (hors Git).

Créer le tag correspondant à la version et le pousser déclenche le workflow
`Eclosia release`. Il teste les règles de mise à jour, compile l’APK signé et
publie l’APK avec son SHA-256. GitHub fournit les archives des sources du tag ;
les sous-modules publics restent identifiés par leurs commits dans le dépôt.

Pour l’updater sans connexion GitHub dans l’application, le dépôt et ses Releases
doivent être accessibles publiquement.

## Provenance

Sources : https://github.com/rommapp/argosy-launcher
Commit de départ : `4e2e1ade016a543c0f85b8ba10ca1ace63828ad4`.
La licence GPL-3.0 originale et les crédits amont sont conservés.
Les mentions d’Argosy dans les classes et la documentation amont désignent la base,
pas une affiliation officielle d’Eclosia à l’équipe Argosy.
