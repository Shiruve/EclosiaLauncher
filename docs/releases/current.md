# a0.0.1-08

Corrige l’import de ressources manquant dans EclosiaBrowserViewModel qui empêchait a07 de compiler. Aucun APK a07 n’a été publié. Les changements préparés pour a07 sont inclus ci-dessous, avec les mêmes limites de validation.

- Corrige l’erreur Kotlin ScreenScraper qui empêchait a06 de compiler ; inclut les corrections Artwork et les améliorations visuelles préparées dans a06.
- Ajout des raccourcis Android modernes demandés par JoiPlay, Peanuts Native et les autres applications : confirmation, icônes conservées, mise à jour par identité et lancement via Android.
- Dossier JoiPlay pour ses raccourcis. Les raccourcis Peanuts documentés sont rapprochés des jeux Switch par identifiant, sans nouvelle carte lorsqu’un jeu de bibliothèque correspond. Sinon, ils restent visibles dans Switch ou un dossier Peanuts Native.
- Un build natif détecté devient prioritaire sur l’émulateur de plateforme ; le choix explicite d’un autre émulateur pour ce jeu reste prioritaire.
- Badge NATIF, menu de sélection, retrait des raccourcis et suppression confirmée des fichiers de build accessibles (.nup/.nutshell). ROMs, sauvegardes et serveur RomM conservés. Les packs privés restent gérés dans Peanuts.
- Menu latéral, tri persistant (nom, dernière session, temps joué, date d’ajout), disposition de 2 à 6 lignes, commandes X/Y et tactile. Fond configurable du thème conservé.

Eclosia doit être l’accueil Android par défaut pour recevoir les raccourcis. Depuis JoiPlay, utiliser Ajouter à l’accueil ; les raccourcis épinglés dans un autre lanceur doivent être recréés. Les anciens broadcasts INSTALL_SHORTCUT ne sont pas pris en charge.

Le seuil de reproduction Cocoon de 90 % n’est pas attesté : préréglages, édition des dossiers, Pods et plusieurs écrans de réglages restent différents. Voir docs/cocoon-coverage.md. La Thor n’était plus détectée en USB lors de cette livraison : test physique JoiPlay/Peanuts/RomM et validation des deux écrans encore nécessaires.

## Correctifs a06 inclus

- Correction du plantage dès l’ouverture de Options > Artwork : les six onglets possèdent leurs libellés, leur action de réinitialisation et leur titre d’import.
- ScreenScraper : le test utilise désormais l’endpoint de compte ssuserInfos.php et contrôle l’identité retournée. Les identifiants développeur et utilisateur restent nécessaires ; connexion réelle encore à valider.
- Typographie arrondie Nunito intégrée sous licence OFL, avec priorité conservée aux polices personnalisées.
- Coins de sélection plus épais et halo renforcé, dock à boutons circulaires colorés, en-tête de dossier avec retour tactile.
- Le fond de la bibliothèque utilise désormais le décor configurable du thème ; les icônes conservent leurs illustrations et bordures d’origine.

Cette version prépare le rapprochement avec Cocoon. La reproduction des menus, des réglages et des animations reste à poursuivre à partir du relevé conservé dans docs/cocoon-observation.md.

Les tests automatisés protègent les six libellés Artwork et la distinction entre réponse de compte et résultat de recherche ScreenScraper. Validation visuelle de ce build et connexion réelle ScreenScraper encore nécessaires sur la Thor.
