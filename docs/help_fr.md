# aoooa-adb Guide d'utilisation

[简体中文](help.md) | [English](help_en.md) | [Русский](help_ru.md) | [العربية](help_ar.md) | [Español](help_es.md) | **Français**

Document mis à jour le 1er janvier 2027.

## Préface

Si vous êtes nouveau sur aoooa-adb, commencez par Mise en route pour connecter un appareil. Passez ensuite à la mise en miroir d'écran, à la gestion de fichiers ou aux journaux, selon vos besoins. Vous n'avez pas besoin de lire l'intégralité du guide avant de commencer.

- **Contrôleur** : l'appareil exécutant aoooa-adb et initiant les connexions et les actions.
- **Cible** : l'appareil qui accepte la connexion ADB et effectue ces actions. Lorsque vous associez et connectez le même appareil, il agit à la fois comme contrôleur et comme cible.

Ce guide se concentre sur les commandes et les fonctionnalités de aoooa-adb. Les paramètres Android varient selon la version et le fabricant ; suivez les instructions sur votre appareil. Les références à la fin concernent les paramètres système ou des outils tiers, et non les commandes de l'application.

### Autorisations et confidentialité

**Pour utiliser toutes les fonctionnalités, accordez toutes les autorisations et validations système demandées par l'application. Les autorisations manquantes peuvent empêcher le fonctionnement des fonctionnalités associées. Les paramètres d'autorisation disponibles varient selon la version d'Android ; suivez les invites affichées sur votre appareil.**

Les autorisations servent aux usages suivants :

- **Notifications** : saisissez les codes d'appariement à partir de la zone de notification et affichez l'état du service et la progression du téléchargement. Activez les notifications d'application avant de coupler cet appareil.
- **Réseau et appareils à proximité** : connectez-vous via le débogage sans fil et découvrez les appareils sur le réseau local. L'accès au réseau est également utilisé pour vérifier les mises à jour et télécharger des APK. Certaines autorisations sont accordées automatiquement par Android sans invite distincte.
- **Accès aux fichiers** : lisez les fichiers et les APK que vous sélectionnez pour le transfert ou l'installation. En fonction de votre système, l'accès peut être accordé via une autorisation de stockage ou le sélecteur de fichiers système.
- **Liste des applications installées** : vous permet de sélectionner les applications installées sur cet appareil et de les installer sur l'appareil cible.
- **Accès USB** : autorisez l'application à accéder à un périphérique USB connecté. Vous devez également approuver le débogage USB sur le périphérique cible.
- **Installer des applications inconnues** : installez les mises à jour des applications via le programme d'installation du package système.
- **Autorisation Shizuku** : utilisez les fonctionnalités qui s'appuient sur Shizuku, telles que la capture de journaux via Shizuku. Démarrez Shizuku et accordez l’accès avant d’utiliser ces fonctionnalités. Cette autorisation n'est pas requise si vous ne les utilisez pas.

**Cette application ne vole pas vos données privées. Les autorisations sont utilisées uniquement pour fournir des fonctionnalités telles que les connexions d'appareils, le débogage, les transferts de fichiers, la gestion des applications et la journalisation, et non pour collecter des données privées sans votre autorisation.**

Les vérifications de mise à jour et les téléchargements d'APK contactent les serveurs de mise à jour ou les services de téléchargement ; toutes les fonctionnalités ne fonctionnent pas entièrement hors ligne. Les journaux et les sorties de commandes peuvent contenir des informations sensibles. Examinez-les avant de les partager et supprimez les détails sensibles avant de soumettre vos commentaires. Soyez prudent lorsque vous autorisez des clients MCP : autoriser un client à exécuter des commandes peut lui donner accès aux données sur l'appareil cible.

## Contenu

- [1. Mise en route](#1-pour-commencer)
- [2. Configuration MCP](#2-configuration-mcp)
- [3. Commentaires](#3-commentaires)
- [4. Mode de contrôle et mise en miroir de l'écran](#4-mode-de-contrôle-et-mise-en-miroir-de-lécran)
- [5. Gestion des fichiers et des applications](#5-gestion-des-fichiers-et-des-applications)
- [6. Journaux en direct](#6-journaux-en-direct)
- [7. Sauvegarde, restauration et mises à jour](#7-sauvegarde-restauration-et-mises-à-jour)
- [8. Notes sur les fonctionnalités](#8-notes-sur-les-fonctionnalités)
- [Références](#références)
- [Postface](#postface)

## 1 Pour commencer

### 1.1 Débogage USB (connexion filaire)

Sur le téléphone exécutant cette application, activez la connexion OTG si votre système fournit ce commutateur. Sur le périphérique cible, activez « Débogage USB » (USB debugging) dans les options du développeur. Les noms et emplacements des paramètres varient selon le téléphone ; veuillez rechercher les étapes pour votre modèle si nécessaire. Les instructions spécifiques à l'appareil ne sont pas couvertes ici.

Sur l'écran d'accueil de aoooa-adb, appuyez sur le menu à trois lignes en haut à gauche et sélectionnez débogage filaire. Connectez les appareils à l'aide d'un câble de données USB et d'un adaptateur OTG si nécessaire. Autorisez l'application à accéder au périphérique USB, puis déverrouillez le périphérique cible et approuvez son invite de débogage USB. Si la connexion ne démarre pas automatiquement, appuyez sur le bouton de connexion sur la page de débogage filaire. Lorsque l'état en haut à droite passe de « Déconnecté » (Disconnected) à « Connecté » (Connected), la connexion est prête.

### 1.2 Débogage sans fil

#### Activer le débogage sans fil (Android 11 et versions ultérieures)

Suivez ces étapes sur le périphérique cible. Si vous associez ce téléphone à lui-même, utilisez les paramètres de ce téléphone.

1. Ouvrez « Paramètres > À propos du téléphone » (Settings > About phone) et recherchez « Numéro de build » (Build number). Sur certains téléphones, il se trouve sous « Informations sur le logiciel » (Software information) ou « Informations sur la version » (Version information). Appuyez dessus sept fois et entrez votre code PIN ou votre mot de passe de verrouillage d'écran si vous y êtes invité, jusqu'à ce que le mode développeur soit activé. Ignorez cette étape si elle est déjà activée.
2. Revenez aux paramètres et recherchez « Options pour les développeurs » (Developer options), généralement sous « Système » (System) ou « Paramètres supplémentaires » (Additional settings). Vous pouvez également le rechercher dans Paramètres.
3. Connectez le téléphone au Wi-Fi, ouvrez « Options pour les développeurs > Débogage sans fil » (Developer options > Wireless debugging) et activez-le. Si vous êtes invité à autoriser le débogage sur le réseau actuel, approuvez uniquement si vous faites confiance au réseau.
4. Ouvrez la page Détails du débogage sans fil pour rechercher l'adresse IP et le port de connexion. Sélectionnez « Associer l'appareil avec le code d'appariement » (Pair device with pairing code) pour voir l'adresse IP d'appariement, le port d'appariement et le code d'appariement.

Les noms et emplacements des paramètres varient selon le téléphone. Ces étapes sont uniquement à titre de référence ; suivez ce que votre appareil affiche réellement. Si une option est manquante ou si les étapes ne fonctionnent pas, recherchez les instructions correspondant à la marque, au modèle et à la version du système de votre téléphone. Les méthodes spécifiques à l'appareil ne sont pas couvertes ici. Cette méthode de couplage ne s'applique pas à Android 10 ou version antérieure.

#### Se connecter à un appareil

Ouvrez l'application. La page de débogage sans fil est affichée par défaut ; passez-y si nécessaire.

- **Android 10 et versions antérieures** : l'activation du débogage USB seule n'active pas les connexions sans fil. Cette application peut activer le port `5555` sur la cible via une connexion ADB existante. Si vous n'êtes pas encore connecté, suivez [Débogage USB](#11-débogage-usb-connexion-filaire) pour vous connecter par USB et approuver le débogage sur la cible. Sur le contrôleur, ouvrez « Outils » (Tools), recherchez « État du débogage sans fil (5555) » (Wireless Debugging Status(5555)) dans « Informations sur le périphérique connecté » (Connected Device Info) et appuyez sur « Activé » (On). La connexion ADB actuelle se fermera lors du changement de mode. Revenez au débogage sans fil sur l'accueil et entrez le `IP:5555` de la cible dans le champ de connexion générale. Si la cible écoute déjà sur un autre port, utilisez plutôt ce port. Il s'agit d'une connexion TCP/IP, et non de la procédure de couplage Android 11+ ci-dessous.
- **Android 11 et versions ultérieures** : associez l'appareil avant de vous connecter pour la première fois, comme décrit ci-dessous. Pour un appareil précédemment couplé, saisissez l'adresse IP et le port de connexion depuis sa page de détails de débogage sans fil dans le champ de connexion générale de l'application, au format `IP:port`, puis appuyez sur Connecter.

**Le port d'appairage et le port de connexion sont différents. Utilisez le port dans la boîte de dialogue du code de couplage pour le couplage et le port sur la page de détails du débogage sans fil pour la connexion. L'adresse IP ou le port peuvent changer après le redémarrage du débogage sans fil ou la commutation de réseaux. Vérifiez les valeurs actuelles plutôt que de réutiliser une ancienne adresse.**

### 1.3 Couplage sans fil

Les appareils Android 11 et versions ultérieures prenant en charge le débogage sans fil du système peuvent être couplés et connectés sans ordinateur ni câble. Activez d’abord le débogage sans fil en suivant les étapes ci-dessus.

Sous « Couplage Android 11+ » (Android 11+ Pairing), choisissez si vous souhaitez coupler cet appareil ou un autre appareil, puis suivez les invites.

#### Associer cet appareil

Activez les notifications pour l'application, sélectionnez « Associer cet appareil » (Pair This Device) et suivez les invites de l'application. Ouvrez « Débogage sans fil > Associer l'appareil avec le code d'appairage » (Wireless debugging > Pair device with pairing code) dans les paramètres de votre téléphone. Gardez la boîte de dialogue de couplage ouverte, déroulez le volet de notification, puis saisissez et envoyez le code actuel via la notification de couplage de l'application.

La saisie de code basée sur les notifications nécessite que les notifications d'application soient activées. Utilisez le code affiché dans la boîte de dialogue actuelle ; s'il expire, procurez-vous-en un nouveau.

#### Associer un autre appareil

Connectez le contrôleur et la cible au même réseau local. Trois modes d'appairage sont disponibles ; les deux premiers sont recommandés :

- **Smart Pairing** : sur l'appareil cible, ouvrez « Débogage sans fil > Associer l'appareil avec le code d'appairage » et laissez la boîte de dialogue ouverte. L'application découvre automatiquement l'adresse et le port d'appairage. Sélectionnez l'appareil cible et entrez son code d'appairage.
- **Appairage QR** : sur l'appareil cible, sélectionnez « Associer l'appareil avec le code QR » (Pair device with QR code). Utilisez cet appareil pour scanner le code QR affiché par cette application, puis suivez les instructions.
- **Couplage manuel** : ouvrez la boîte de dialogue du code de couplage sur l'appareil cible, puis entrez l'adresse IP, le port de couplage et le code de couplage de cette boîte de dialogue dans cette application.

Si « Smart Pairing » ou « QR Code Pairing » ne trouve plus de nouveaux appareils, voir [La découverte s'arrête après 60 secondes](#81-associer-un-autre-appareil-la-découverte-sarrête-après-60-secondes).

Le couplage ne signifie pas nécessairement que l'appareil est connecté. Si l'état en haut à droite indique toujours « Déconnecté », revenez à la page de détails de débogage sans fil de l'appareil cible et saisissez son adresse IP et son port de connexion dans le champ de connexion générale de l'application.

### Remarques importantes

Toutes les opérations de débogage sans fil ci-dessus, sur Android 11 et versions ultérieures et Android 10 et versions antérieures, nécessitent que les appareils soient sur le même réseau local. Même sur le même réseau Wi-Fi, un paramètre d'isolation du réseau invité ou du routeur peut empêcher les appareils de se joindre. Si la découverte échoue, essayez le couplage manuel et vérifiez vos paramètres réseau.

Activez le débogage uniquement sur les réseaux approuvés. Ne partagez pas les codes de couplage avec des inconnus et n'autorisez pas des appareils que vous ne reconnaissez pas. Désactivez le débogage sans fil lorsqu'il n'est plus nécessaire.

## 2 Configuration MCP

Ouvrez « Paramètres > Paramètres MCP » (Settings > MCP Settings) dans l'application pour configurer MCP. Le service MCP (Model Context Protocol) permet aux clients IA tels que Claude Desktop et Cursor d'appeler les outils intégrés de l'application via un protocole standard pour distribuer et déboguer l'appareil connecté. Le serveur privilégie la version 2025-11-25 du protocole MCP et reste compatible avec les clients 2025-06-18 et 2024-11-05 ; le serveur et les outils déclarent des icônes intégrées, que les clients compatibles affichent comme icône de l'application.

### 2.1 Commutateur de service et modes de communication

- **Activer le serveur MCP** : commutateur principal. Pendant l'exécution, l'état en cours est affiché dans la barre de notifications.
- **Autoriser l'accès au réseau local** : lorsqu'il est activé, les appareils sur le même réseau peuvent atteindre le service MCP local. Une boîte de dialogue d'avertissement de risque apparaît avant l'activation et l'authentification par jeton est fortement recommandée. Si vous ne le désactivez toujours pas, utilisez-le uniquement sur un réseau de confiance.
- **Modes de communication** : le mode HTTP standard (SHTTP) et le mode streaming SSE peuvent être activés dans n'importe quelle combinaison, mais au moins un doit rester activé ; le mode SSE a un nombre maximum de clients configurable (par défaut 2). La modification des modes entraîne un redémarrage du service.
- **Adresse d'écoute et configuration client** : appuyez sur l'adresse d'écoute pour la copier ; la "Client Config (Official JSON)" peut être collée directement dans des clients tels que Claude Desktop et Cursor.
- **Server Config** : définissez le port d'écoute (1024–65535) et le jeton d'accès au service (régénérable). Lorsque la vérification d'authentification est activée, les clients doivent présenter le jeton.

### 2.2 Règles de blocage de sécurité

La section « Règles de sécurité » (Security Rules) bloque les commandes à haut risque demandées par les clients et prend en charge l'ajout, la modification et la suppression par lots :

- **Correspondance exacte** : intercepte lorsque la chaîne de commande découpée correspond exactement.
- **Verb match** : intercepte lorsque le verbe de commande principal correspond après l'expansion de la commande enchaînée.
- Chaque règle peut comporter une description, renvoyée à l'IA comme explication lorsqu'une interception se déclenche.

### 2.3 Outils disponibles

- **Exécuter la commande shell (`execute_shell_command`)** : exécute des commandes shell non interactives sur l'appareil Android connecté pour la gestion du système, les requêtes d'état et le filtrage des journaux ; la sortie trop longue est mise en cache dans les pages et peut être lue davantage en transmettant un numéro de page.
- **Liste des règles de sécurité (`list_security_rules`)** : renvoie les règles de blocage de sécurité actives (mode, modèle et description) afin que l'IA puisse éviter de manière proactive les commandes interdites à haut risque.

### Remarques importantes

- Ne vous fiez pas uniquement aux règles ; ils peuvent être contournés.
- Activez toujours l'authentification par jeton lors de l'activation de l'accès au réseau local.
- Autorisez les clients avec prudence : un client autorisé à exécuter des commandes peut accéder aux données sur l'appareil cible.

## 3 Commentaires

Si quelque chose ne va pas, réessayez d’abord la fonctionnalité. Si vous voyez un message d'erreur que vous ne comprenez pas, essayez de le rechercher en ligne. Si cela ne résout pas le problème, enregistrez les journaux, puis redémarrez l'application et réessayez ; si le problème persiste, vous pouvez également redémarrer votre téléphone après avoir enregistré les journaux. N'effacez pas d'abord les journaux ou les données de l'application, car cela pourrait supprimer les informations nécessaires à l'enquête.

- **Journaux de l'écran d'accueil** : appuyez sur « Copier le journal » (Copy Log) dans le panneau de journal de l'écran d'accueil, puis collez le texte dans un fichier ou une note et enregistrez-le. Ne comptez pas uniquement sur le presse-papiers pour conserver vos journaux.
- **Diagnostics de l'application** : Sur le contrôleur, ouvrez « Paramètres > Diagnostics de l'application » (Settings > App diagnostics) et appuyez sur « Exporter tous les journaux » (Export all logs) pour enregistrer un ZIP. Pour exporter un seul journal, appuyez sur « Afficher tous les journaux » (View all logs), ouvrez le journal et appuyez sur « Exporter » (Export). Pour en exporter plusieurs, choisissez « Modifier » (Edit) dans le menu en haut à droite, sélectionnez les journaux et exportez-les au format ZIP. Vous pouvez également ouvrir le « Guide d'utilisation » (Usage guide) et les « Commentaires » (Feedback) à partir des diagnostics de l'application.
- **Rechercher manuellement les fichiers journaux de l'application** : ils sont généralement stockés dans `/sdcard/Android/data/com.aoooa.adb/files/logs/`. Certains systèmes restreignent l'accès à `Android/data` et l'application utilise un répertoire interne si le stockage externe n'est pas disponible. Essayez d'abord d'exporter via « Diagnostics de l'application » (App diagnostics). Il s'agit des journaux d'exécution de l'application, et non de Logcat en direct.

Si le redémarrage ne résout pas le problème, ouvrez un problème sur la [page des problèmes GitHub](https://github.com/aoooa101/aoooa-adb-android/issues). Incluez les journaux enregistrés, l'heure du problème, les étapes pour le reproduire, le modèle de votre téléphone, la version Android et la version de l'application. Un compte GitHub est requis pour soumettre un problème.

Les journaux peuvent contenir des informations sensibles. Rédigez-le avant de le soumettre et ne joignez pas de mots de passe, de jetons, de codes de couplage ou de clés privées ADB.

## 4 Mode de contrôle et mise en miroir de l'écran

Établissez une connexion ADB sur l’onglet Accueil du contrôleur. Ouvrez « Console » dans le menu de navigation inférieur, appuyez sur l'icône à trois lignes en haut à gauche et choisissez « Mode de contrôle » (Control Mode). Les connexions Fastboot ne prennent pas en charge la mise en miroir d'écran.

1. Choisissez un niveau « Qualité vidéo » (Video quality). Activez « Affichage demi-écran » (Half-screen display) pour une vue demi-écran ou laissez-le désactivé pour le plein écran.
2. Activez « Autoriser le contrôle » (Allow control) pour envoyer les saisies tactiles et clavier à la cible, ou laissez-le désactivé pour la visualisation uniquement. Activez « Audio » séparément si vous souhaitez entendre la cible. Cela fonctionne indépendamment de « Autoriser le contrôle ».
3. Appuyez sur « Connecter » (Connect) pour commencer la mise en miroir. Appuyez sur « Déconnecter » (Disconnect) lorsque vous avez terminé.

**Si l'image saccade, si le téléphone chauffe ou si la connexion sans fil est instable, essayez de réduire la qualité vidéo. Si vous voyez l'image mais n'entendez rien, vérifiez d'abord que « Audio » est activé. Si l'application revient à la vidéo coupée, le flux audio n'a pas pu démarrer ou n'est pas pris en charge. Vous pouvez toujours voir l'image.**

## 5 Gestion des fichiers et des applications

### 5.1 Gestionnaire de fichiers

Après vous être connecté à la cible, ouvrez « Console » sur le contrôleur, appuyez sur l'icône à trois lignes en haut à gauche et choisissez « Gestionnaire de fichiers » (File Manager). Les répertoires affichés appartiennent à la cible.

- **Parcourir et organiser les fichiers** : utilisez le champ "Chemin du périphérique" (Device Path) en haut pour afficher ou saisir un chemin sur la cible, et les contrôles adjacents pour rechercher le répertoire actuel ou actualiser. Appuyez sur "Ajouter" (Add) pour créer un dossier. Dans le menu d'action d'un fichier cible, choisissez "Renommer" (Rename), "Copier" (Copy), "Déplacer" (Move), "Propriétés" (Properties) ou "Supprimer" (Delete) pour l'action correspondante. Le collage n’écrase jamais une cible portant le même nom.
- **Télécharger un fichier** : ouvrez le répertoire de destination sur la cible, appuyez sur "Télécharger un fichier" (Upload File) et sélectionnez le fichier sur le contrôleur.
- **Télécharger un fichier** : Choisissez "Télécharger" (Download) dans le menu d'action du fichier cible, puis choisissez où l'enregistrer sur le contrôleur.
- **Installer une application ou exécuter un script** : pour un fichier APK, choisissez « Installer l'APK » (Install APK) dans le menu d'action. Pour un fichier de script, choisissez « Exécuter le script » (Run Script) ; le script s'exécute avec les privilèges ADB, alors assurez-vous de faire confiance à sa source.
- **Modifier les autorisations du fichier** : pour un fichier standard, choisissez "Autorisations" (Permissions) dans le menu d'action pour afficher les autorisations actuelles et modifiez-les avec "Changer de propriétaire" (Change owner), "Changer de groupe" (Change group) ou "Autorisations". La case « Élever (SU) » (Elevate (SU)) s'applique uniquement à la boîte de dialogue actuelle et doit être cochée à nouveau après la réouverture. Lorsque cette case n'est pas cochée, les commandes s'exécutent en tant qu'utilisateur du shell ADB (généralement l'utilisateur du shell). Lorsqu'ils sont cochés, ils s'exécutent en tant que root via le binaire su du périphérique, ce qui est utile pour les fichiers auxquels l'utilisateur du shell ne peut pas accéder ; votre téléphone peut vous demander d'accorder l'accès root la première fois.

**Gardez la connexion ouverte pendant les transferts. La suppression d'un fichier ou d'un dossier le supprime de la cible et ne peut être annulée. Vérifiez le chemin avant de continuer. Les autorisations des dossiers ne peuvent pas être modifiées.**

### 5.2 Gestionnaire d'applications

Choisissez "App Manager" dans le même menu pour voir les applications sur la cible. Vous pouvez installer un APK depuis le contrôleur ou sélectionner une application déjà installée sur le contrôleur. Vérifiez le périphérique affiché à côté de « Installer la cible » (Install target) avant de continuer.

- **Installation en streaming ADB** : envoie l'APK directement à la session d'installation du système de la cible sans préparer au préalable un fichier APK temporaire.
- **ADB Push Install** : installe l'APK dans `/data/local/tmp` sur la cible avant de l'installer. Vous pouvez activer « Supprimer automatiquement l'APK temporaire lors de l'installation » (Automatically delete temporary APK upon installation).
- **Actions d'application** : appuyez sur une application sur la cible pour ouvrir son menu d'action, où vous pouvez "Lancer" (Launch), "Forcer l'arrêt" (Force Stop), "Vider le cache" (Clear Cache), "Effacer les données" (Clear Data), "Désactiver" (Disable), "Désinstaller" (Uninstall), "Extraire l'APK" (Extract APK) ou afficher "Détails de l'application" (App Details). Les applications système désinstallées pour l'utilisateur actuel peuvent être restaurées à partir des « Applications système désinstallées » (Uninstalled System Apps).
- **Filtrer et rechercher** : recherchez par nom d'application ou nom de package en haut, ou filtrez par "Toutes les applications" (All Apps), "Applications système" (System Apps), "Applications utilisateur" (User Apps), "Applications en cours d'exécution" (Running Apps), "Applications désactivées" (Disabled Apps) ou "Applications système désinstallées".

**Les actions telles que Effacer les données, Désinstaller et Désactiver ne peuvent pas être annulées. Vérifiez l'application avant de continuer.**

## 6 Journaux en direct

Ouvrez « Console » sur le contrôleur, appuyez sur l'icône à trois lignes en haut à gauche et choisissez « Journaux » (Logs). Appuyez sur le bouton de lecture en bas à droite pour démarrer la capture et appuyez sur pause pour arrêter. Vous pouvez filtrer par niveau de journalisation, rechercher des mots-clés ou définir une liste blanche ou une liste noire d'applications dans les paramètres du journal.

- **Capturez les journaux système de la cible** : établissez d'abord une connexion ADB. L'application tente de capturer Logcat via la connexion ADB actuelle avant d'utiliser toute autre source.
- **Capturez les journaux système du contrôleur** : suivez [Associer cet appareil](#associer-cet-appareil), établissez une connexion ADB au contrôleur lui-même, puis démarrez la capture dans "Journaux". **Shizuku n'est pas requis.** Si vous préférez utiliser Shizuku, déconnectez la connexion ADB actuelle, démarrez Shizuku sur le contrôleur et autorisez cette application avant de capturer. L'application essaie d'abord la connexion ADB actuelle et utilise Shizuku autorisé uniquement si elle ne peut pas démarrer la capture via ADB. Consultez le [manuel d'utilisation officiel de Shizuku](https://shizuku.rikka.app/guide/setup/) pour la configuration.
- **Dépanner aoooa-adb lui-même** : Enregistrez le "Journal du terminal" (Terminal Log) de l'écran d'accueil ou les journaux d'exécution détaillés décrits dans [Commentaires](#3-commentaires). Ce ne sont pas les journaux système capturés en mode « Journaux ».

## 7 Sauvegarde, restauration et mises à jour

### 7.1 Sauvegarde et restauration

Sur le contrôleur, ouvrez « Paramètres > Sauvegarde et restauration » (Settings > Backup & Restore). Les paramètres de l'application et les clés ADB sont exportés séparément.

- **Paramètres d'exportation/Paramètres d'importation** : utilisez-les pour déplacer les préférences telles que le thème et la langue, les catégories personnalisées, les préréglages de commandes et certains paramètres MCP. L'importation peut écraser les paramètres existants, alors sauvegardez d'abord votre configuration actuelle.
- **Exporter la clé ADB / Importer la clé ADB** : utilisez-les pour déplacer les informations d'identification ADB entre les contrôleurs. L'importation remplace les informations d'identification actuelles, de sorte que les cibles précédemment connectées peuvent nécessiter une autorisation ou un nouveau couplage.

**Les sauvegardes des paramètres peuvent inclure un jeton MCP et les fichiers de clés ADB contiennent une clé privée. Conservez les deux types de fichiers en sécurité et ne les partagez pas sous forme de journaux.**

### 7.2 Vérifier les mises à jour

Sur le contrôleur, ouvrez « Paramètres > À propos » (Settings > About) et appuyez sur « Rechercher les mises à jour » (Check for Updates). Si une mise à jour est disponible, suivez les invites de l'application pour la télécharger et l'installer à l'aide du programme d'installation du package système. Si Android bloque l'installation à partir de cette source, suivez l'invite du système pour accorder l'autorisation. Cela met à jour aoooa-adb sur le contrôleur ; il n'installe pas d'APK sur la cible.

## 8 Notes sur les fonctionnalités

### 8.1 Associer un autre appareil : la découverte s'arrête après 60 secondes

**Le couplage et la connexion sont des étapes distinctes.** Le couplage établit la confiance en utilisant l'adresse, le port de couplage et le code de la boîte de dialogue de couplage de la cible, ou en scannant un code QR. La connexion ADB utilise l'adresse et le port de connexion affichés sur l'écran principal de débogage sans fil de la cible.

La boîte de dialogue « Associer un autre appareil » (Pair Another Device) recherche le **port de connexion** en arrière-plan afin qu'il puisse se connecter automatiquement après l'appairage. « Smart Pairing » et « QR Code Pairing » écoutent également le **port de couplage** séparément. Après 60 secondes, la boîte de dialogue arrête les deux écouteurs en arrière-plan. **Il s'agit d'une limite sur la découverte de ports, et non sur la durée de vie du code d'appairage. Il ne ferme pas la boîte de dialogue, ne désactive pas le débogage sans fil et ne déconnecte pas une session ADB active.**

Une fois le couplage réussi, l'application utilise le port de connexion qu'elle a déjà trouvé ou le recherche à nouveau brièvement. S'il indique toujours "Déconnecté", entrez le `IP:connection-port` depuis l'écran principal de débogage sans fil de la cible dans le champ de connexion générale du contrôleur. N'utilisez pas le port de la boîte de dialogue d'appairage ou associez-le à nouveau simplement parce que la connexion automatique n'a pas démarré.

- **La cible n'est pas encore apparue** : fermez et rouvrez « Associer un autre appareil », puis ouvrez à nouveau la boîte de dialogue du code d'appairage sur la cible ou scannez à nouveau le code QR. "Actualiser" (Refresh) dans "QR Code Pairing" génère uniquement un nouveau code QR ; il ne redémarre pas la découverte.
- **La cible est déjà apparue** : Si la cible affiche toujours un code d'appairage valide, vous pouvez le saisir et continuer. Vous n’avez pas besoin de recommencer simplement parce que la découverte s’est arrêtée.
- **La cible n'apparaît toujours pas** : passez à « Appairage manuel » (Manual Pairing) et saisissez l'adresse IP, le port d'appairage et le code d'appairage actuellement affichés sur la cible. L'appairage manuel ne repose pas sur la découverte.

### 8.2 Outils

Ouvrez « Outils » dans la navigation inférieure du contrôleur pour exécuter les actions suivantes sur l'appareil connecté. Appuyez sur l'icône à trois lignes en haut à gauche pour basculer entre « Outils » et « Préréglages » (Presets) :

- **Informations sur l'appareil connecté** : affiche l'état de la connexion, le modèle, le système d'exploitation, la batterie, SELinux, etc. Sur Android 10 et versions antérieures, appuyez sur « Activé » ou « Désactivé » (Off) dans la ligne « État du débogage sans fil (5555) » pour activer ou désactiver l'écoute du port 5555 sur la cible.
- **Congélateur d'applications en cache** : active ou désactive le congélateur d'applications en cache de la cible ; l'état actuel est affiché comme « Activé » (Enabled) ou « Désactivé » (Disabled).
- **Modifier le DPI de l'écran** : affiche la densité physique par défaut et la densité actuelle. Entrez une « Valeur DPI cible » (Target DPI Value) dans la boîte de dialogue et confirmez pour l'appliquer, ou appuyez sur « Réinitialiser les valeurs par défaut » (Reset Default).
- **Capture d'écran** : capture l'écran actuel de la cible pour un aperçu ; vous pouvez « Enregistrer dans la galerie » (Save to Gallery), « Reprendre » (Retake) ou « Supprimer le fichier distant » (Delete Remote File).
- **ADB Auth** : analyse les applications privilégiées ou framework installées sur la cible, vous permet de les sélectionner et accorde des autorisations ou démarre les services par lots. Les résultats apparaissent dans « Résultat de l'autorisation ADB » (ADB Authorization Result).
- **Push File to Device** : Sélectionnez un fichier local et un « Répertoire cible » (Target Directory), puis appuyez sur « Démarrer le transfert » (Start Transfer).
- **Image de partition Flash** : en mode Fastboot, sélectionnez un fichier .img, entrez la « Partition cible » (Target Partition) et appuyez sur « Flash maintenant » (Flash Now). Les partitions clignotantes sont risquées ; confirmez que l’image correspond à la partition avant de continuer.

**La plupart des outils nécessitent une connexion ADB et les outils Fastboot nécessitent une connexion Fastboot. Les boutons qui ne s'appliquent pas sont désactivés lorsqu'aucun appareil n'est connecté ou que l'appareil est en mode Fastboot.**

### 8.3 Préréglages

Sur la page « Outils », appuyez sur l'icône à trois lignes en haut à gauche et choisissez « Préréglages ». L'application comprend des commandes intégrées sous « Frameworks », « Système », « Power » et « Fastboot ». Appuyez sur une commande pour l'exécuter sur la cible et afficher le résultat.

- Utilisez la recherche supérieure pour filtrer les commandes. Le menu en haut à droite vous permet de « Ajouter une commande personnalisée » (Add Custom Command), « Nouvelle catégorie » (New Category) ou de saisir « Gérer » (Manage) pour tout sélectionner, « Déplacer vers la catégorie » (Move to Category) et « Supprimer la sélection » (Delete Selected).
- Dans « Paramètres > Général » (Settings > General), appuyez sur « Restaurer les préréglages par défaut » (Restore Default Presets) pour restaurer les commandes intégrées ; une invite de confirmation apparaît en premier.
- Appuyer sur une commande alors qu'aucun appareil n'est connecté vous invite à vous connecter en premier.

### 8.4 Console et terminal shell

Ouvrez « Console » dans la navigation inférieure du contrôleur. Il affiche la vue "Shell Terminal" par défaut. Appuyez sur l'icône à trois lignes en haut à gauche pour basculer entre « Shell Terminal », « Journaux », « Mode de contrôle », « Gestionnaire de fichiers » et « Gestionnaire d'applications » ; ce sont les mêmes vues que celles auxquelles vous accédez depuis le menu.

Dans Shell Terminal, entrez une commande et envoyez-la pour qu'elle s'exécute. Au-dessus de l'entrée se trouvent des touches rapides pour Ctrl, Tab (achèvement de la commande), Entrée et des symboles communs. Le menu en haut à droite vous permet de « Copier la sortie » (Copy Output) ou « Effacer » (Clear). Le terminal ne peut pas exécuter de commandes tant qu'aucun appareil n'est connecté.

Le terminal prend en charge les séquences de contrôle ANSI courantes : couleurs du texte et inversion vidéo, effacement de l'écran, déplacement du curseur à gauche et à droite, suppression et insertion de caractères, caractères larges (comme le chinois) alignés sur deux colonnes et tabulations toutes les 8 colonnes. Les programmes qui redessinent tout l'écran (comme top et vi) ne sont pas encore pris en charge ; la sortie est toujours ajoutée ligne par ligne et peut s'afficher de façon brouillée.

### 8.5 Aperçu des paramètres

Ouvrez « Paramètres » (Settings) dans la navigation inférieure. Les pages principales sont :

- **Préférences** : modifiez "Thème" (Theme) ("Suivre le système" (Follow System), "Sombre" (Dark) ou "Clair" (Light)), "Couleur du thème" (Theme Color), "Langue" (Language) et "Action de clic sur le périphérique LAN" (LAN Device Tap Action) (si le fait d'appuyer sur un périphérique LAN découvert se "Connectera directement" (Connect Directly) ou "Remplira l'entrée uniquement" (Fill Input Only)). "Langue" est une liste déroulante avec "Suivre le système" (Follow system), "中文", "English" et "Русский". L'interface n'est actuellement disponible qu'en chinois, anglais et russe ; si la langue du système n'en fait pas partie (y compris avec Suivre le système), elle s'affiche en anglais.
- **Général** : "ADB Proxy" active le commutateur, le port d'écoute et "Autoriser l'accès au réseau local" (Allow LAN Access) (un avertissement de risque apparaît avant d'activer l'accès au réseau local) ; statut « Autorisation de notification » (Notification Permission) et « Accorder » (Grant) ; statut « Ignorer l'optimisation de la batterie » (Ignore Battery Optimization) et « Ouvrir les paramètres » (Open settings) (sur certains systèmes, il faut aussi autoriser l'activité en arrière-plan dans le gestionnaire du téléphone) ; « Mettre à jour les paramètres de notification » (Update Notification Settings) avec « Normal », « 7 jours » (7 Days), « 14 jours » (14 Days) ou « Jamais » (Never) ; et "Restaurer les préréglages par défaut".
- **Paramètres MCP**, **Sauvegarde et restauration**, **Gestion du stockage** (statistiques sur la taille de l'application et nettoyage du cache), **Diagnostics de l'application** et **À propos**.

**ADB Proxy ne prend en charge qu'un sous-ensemble de services ADB, n'est pas un serveur ADB officiel complet et ne fournit aucune authentification supplémentaire. Activez « Autoriser l'accès au réseau local » uniquement sur un réseau de confiance et désactivez-le une fois terminé.**

### 8.6 Questions fréquentes

Ces conseils traitent des situations courantes et ne couvrent pas toutes les causes possibles. Si le problème persiste, enregistrez les journaux et signalez le problème comme indiqué dans [Commentaires](#3-commentaires).

- **La connexion se coupe au bout d'un moment** : cela peut venir de la mise en veille du système ou de restrictions en arrière-plan. Essayez d'abord « Paramètres > Général » (Settings > General) > « Ignorer l'optimisation de la batterie » (Ignore Battery Optimization) et autorisez selon les invites du système ; sur certains téléphones, il faut aussi autoriser l'application à fonctionner en arrière-plan dans le gestionnaire du téléphone. Si la connexion se coupe encore, vérifiez le réseau et l'état du débogage sans fil.
- **Les programmes comme top ou vi s'affichent de façon brouillée dans le terminal** : ces programmes redessinent tout l'écran, ce que le terminal ne prend pas encore en charge ; la sortie est toujours ajoutée ligne par ligne et peut s'afficher de façon brouillée.
- **Avec « Suivre le système » (Follow system), l'interface passe en anglais** : l'interface n'existe qu'en chinois, anglais et russe ; si la langue du système est différente, l'anglais s'affiche. Vous pouvez choisir la langue manuellement dans « Paramètres > Préférences » (Settings > Preferences).
- **Message « [MCP] Impossible de démarrer le serveur : le port … est peut-être occupé »** : le port est peut-être utilisé par un autre programme ; dans « Paramètres > Paramètres MCP » (Settings > MCP Settings), choisissez un autre port entre 1024 et 65535 puis redémarrez le service.
- **Message « Échec de l'authentification ADB » (ADB authentication failed)** : confirmez à nouveau l'autorisation de débogage USB sur la cible puis reconnectez-vous ; pour une connexion sans fil, refaites le couplage. Si cela échoue encore, redémarrez le débogage sans fil sur la cible puis réessayez.
- **Message « Code de couplage incorrect ou échec de la négociation SPAKE2 »** : le code a peut-être expiré. Rouvrez « Associer l'appareil avec un code de couplage » sur la cible pour obtenir un nouveau code, gardez la boîte de dialogue ouverte puis saisissez-le.
- **La vérification des mises à jour signale un problème de réseau ou de limite de requêtes** : cela peut venir du réseau ou d'une limite de requêtes ; réessayez plus tard.
- **L'écran dupliqué devient noir après être passé à une autre application et revenu** : essayez d'abord de déconnecter puis reconnecter ; s'il reste noir, revenez au mode de contrôle et réessayez.

## Références

Ces ressources officielles couvrent les paramètres du système et les outils tiers, et non les commandes de cette application. Les commandes du bureau affichées ici ne représentent pas les boutons ou les fonctionnalités de aoooa-adb.

- [Documentation Android : ADB, débogage USB et débogage sans fil](https://developer.android.com/tools/adb)
- [Documentation Android : Activer les options du développeur](https://developer.android.com/studio/debug/dev-options)
- [Documentation Shizuku : Manuel d'utilisation et configuration](https://shizuku.rikka.app/guide/setup/)

## Postface

Avant de vous connecter, de transférer un fichier ou d'installer une application, vérifiez si l'action s'applique au contrôleur ou à la cible. Si le guide ne correspond pas à ce que vous voyez, suivez les étapes dans [Commentaires](#3-commentaires) et incluez la version de votre application et les différences entre les instructions.

Si ce projet vous aide, pensez à lui donner une étoile sur [GitHub](https://github.com/aoooa101/aoooa-adb-android).
