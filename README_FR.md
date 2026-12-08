# ScrollZen — prototype Android 0.1

Projet Android natif (Java), conçu pour Android 8+ et ciblant Android 11 / Samsung.

## Fonctionnalités prévues dans ce prototype
- Sélection des applications installées à surveiller.
- Seuil quotidien réglable en minutes.
- Notification lorsqu'une application sélectionnée dépasse le seuil pendant qu'elle est au premier plan.
- Service au premier plan avec notification persistante.
- Préférences stockées localement.

## Limites à connaître
- Cette version mesure le temps d'utilisation d'une application, pas les gestes de scrolling.
- Le rappel est déclenché lorsque l'application surveillée est au premier plan et que son temps quotidien cumulé atteint le seuil.
- Android/Samsung peuvent arrêter les services en arrière-plan selon les réglages d'économie d'énergie.
- L'accès « statistiques d'utilisation » doit être autorisé manuellement.
- Le redémarrage automatique après redémarrage du téléphone est préparé, mais nécessite une activation explicite du suivi au moins une fois.
- Ce prototype n'a pas encore été compilé ni testé sur un appareil physique.

## Compilation
Ouvrir ce dossier dans Android Studio, laisser Gradle synchroniser, puis Build > Build Bundle(s) / APK(s) > Build APK(s).

## Compilation à distance (sans installer Android Studio)

Le dossier `.github/workflows/android-build.yml` permet à GitHub Actions de compiler le projet sur une machine distante. Après avoir placé ce dossier dans un dépôt GitHub, ouvrir l'onglet **Actions**, sélectionner **Build ScrollZen APK**, puis cliquer **Run workflow**. À la fin, télécharger l'élément **ScrollZen-APK** dans la section **Artifacts** de l'exécution. Le fichier à installer est `app-debug.apk`.

Aucun SDK Android ni Android Studio n'est nécessaire sur le PC. GitHub Actions fournit la machine de compilation. Pour un dépôt public, les exécutions standard GitHub-hosted sont gratuites selon la documentation GitHub.

Attention : cette compilation est une version de test (debug), pas une version prête à publier sur Google Play. Le code doit encore être compilé et testé sur un vrai Samsung avant de considérer l'application comme fonctionnelle.
