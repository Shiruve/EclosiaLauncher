# Comparaison des écrans : Cocoon 3.12 et Eclosia a03

Observation du 9 décembre 2026 sur la Thor de l'utilisateur, Android 13.
Lecture ADB des écrans et activités, captures, analyse ciblée du manifeste
et des appels Android de l'APK installé. Aucune installation ni modification
des réglages effectuée pendant cette observation. L'APK et les sorties
d'analyse restent hors du dépôt ; ce document ne contient pas son code.

## Écrans réellement exposés

| Panneau | ID logique observé | Dimensions en paysage | Type |
| --- | --- | --- | --- |
| Haut | 0 | 1920 × 1080 | INTERNAL |
| Bas | 4 | 1240 × 1080 | INTERNAL, avec FLAG_PRESENTATION |

Les identifiants doivent être découverts à chaque connexion. Le flag
PRESENTATION ne signifie pas à lui seul qu'un écran est un moniteur externe.

## Fonctionnement observé de Cocoon

- Deux activités natives : MainActivity sur le panneau 0 et
  ExternalDisplayActivity sur le panneau 4. Le second panneau héberge une
  vraie activité, pas une simple fenêtre Presentation.
- Le composant secondaire déclare MAIN / SECONDARY_HOME, singleTop et
  excludeFromRecents. Le lancement explicite fournit ActivityOptions avec
  setLaunchDisplayId et NEW_TASK / MULTIPLE_TASK.
- Le code vérifie l'instance secondaire existante et son écran avant un
  lancement. Une réconciliation remplace l'ancienne instance si nécessaire.
  Le dump réel contient aussi des tâches secondaires anciennes : les flags
  seuls ne garantissent donc pas l'absence de doublons.
- La lecture de l'écran hôte utilise Context.getDisplay sur Android 11+,
  avec WindowManager pour les versions antérieures.
- Le catalogue combine les écrans ordinaires et ceux de la catégorie
  PRESENTATION puis déduplique leurs identifiants.
- La fenêtre secondaire masque les barres système et installe un contenu
  Compose. Les captures fournies définissent le résultat graphique recherché :
  grille et dock en bas, hero et logo en haut.

## Écart Eclosia et limites du diagnostic

La version installée est a0.0.1-03. Son composant SecondaryHomeActivity est
désactivé dans l'état du PackageManager au moment du relevé. Cela explique
l'absence de son activité sur le petit écran, mais ne prouve pas à lui seul
quelle branche du code a provoqué cet état. Les journaux disponibles ne
conservent pas de trace exploitable de ce premier échec.

Le résolveur HOME pointe vers Cocoon au moment du relevé, malgré le choix
Eclosia indiqué auparavant. Aucun choix d'accueil n'a été changé par ADB.

Les corrections a04 portent sur le lancement après hydratation des
préférences, une nouvelle tentative après un ancien refus, la lecture de
l'écran hôte avant attachement de la fenêtre et la migration du profil Thor.
Les rôles restent gérés par DualScreenManager. Ne pas remplacer ses règles
par une copie des flags de Cocoon sans essai de reprise, veille et retour de jeu.

La compilation et les tests émulés ne constituent pas une validation physique
de ces corrections. Une installation autorisée sur la Thor et un contrôle des
deux activités restent nécessaires avant de déclarer ce problème résolu.
