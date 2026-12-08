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

## État de a0.0.1-01

Base Argosy importée avec identité et distribution Eclosia. Les fonctions amont
ne constituent pas une validation des exigences ci-dessus. L’apparence Cocoon,
JoiPlay et la restriction de suppression sont des étapes suivantes.
Ne pas considérer la synchronisation des sauvegardes comme validée avant un
essai avec des copies de test sur la console et le serveur personnel.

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
