# 🤖 Veracity Analyzer

> **Détecte en temps réel si un utilisateur Android est un humain ou un bot — grâce à l'analyse biomécanique des interactions tactiles.**

---

## 📱 Présentation

**Veracity Analyzer** est une application Android qui utilise un **Service d'Accessibilité** pour analyser le comportement tactile d'un utilisateur et lui attribuer un **Score de Véracité** entre 0% et 100%.

| Score | Niveau | Signification |
|-------|--------|---------------|
| 🟢 > 70% | Humain | Comportement naturel et organique |
| 🟠 30–70% | Mitigé | Comportement incertain |
| 🔴 < 30% | Robot 🤖 | Comportement mécanique et suspect |

---

## ✨ Fonctionnalités

- **Analyse en temps réel** via un `AccessibilityService` Android
- **Score biomécanique** basé sur 4 critères précis
- **Sessions de 5 minutes** avec rotation automatique
- **Génération de rapports Markdown** (`.md`) à la fin de chaque session
- **Export du rapport** par Email, Bluetooth, ou toute app Android
- **Boutons de simulation** pour tester le système sans vrai bot
- **Interface claire** avec code couleur dynamique (rouge / orange / vert)

---

## 🧮 Algorithme de Scoring

Le score est calculé en soustrayant des **points de suspicion** (max 100) sur 4 critères :

### Critère 1 — Précision des clics (25 pts)
Un bot clique souvent **pile au centre** d'un élément UI. Un humain rate légèrement.
- Distance moyenne < 5 px → **+25 pts de suspicion**
- Distance moyenne > 30 px → **0 pt** (naturel)

### Critère 2 — Régularité des appuis (25 pts)
Un bot maintient ses appuis avec une **durée parfaitement constante**.
- Écart-type < 20 ms → **+25 pts de suspicion**
- Écart-type > 150 ms → **0 pt** (naturel)

### Critère 3 — Régularité des frappes clavier (25 pts)
Un bot tape ses caractères à **intervalles parfaitement réguliers**.
- Écart-type < 30 ms → **+25 pts de suspicion**
- Écart-type > 200 ms → **0 pt** (naturel)

### Critère 4 — Rectitude des swipes (25 pts)
Un bot effectue des balayages **parfaitement droits**. Un humain courbe légèrement.
- Déviation max < 10 px → **+25 pts de suspicion**
- Déviation max > 80 px → **0 pt** (naturel)

```
Score Final = 100 - (somme des 4 scores de suspicion)
```

---

## 📂 Structure du Projet

```
app/src/main/
├── java/com/veracity/analyzer/
│   ├── MainActivity.kt                  # UI principale
│   ├── VeracityViewModel.kt             # ViewModel (StateFlow)
│   ├── VeracityAccessibilityService.kt  # Cœur de l'analyse
│   └── data/
│       ├── VeracitySession.kt           # Données d'une session
│       ├── SuspiciousEvent.kt           # Événement suspect horodaté
│       └── VeracityRepository.kt        # Singleton de partage d'état
├── res/
│   ├── layout/activity_main.xml
│   ├── xml/accessibility_service_config.xml
│   └── xml/file_paths.xml              # FileProvider pour export MD
└── AndroidManifest.xml
```

---

## 🚀 Compilation et Installation

### Prérequis
- **Android Studio** (recommandé) ou Java 17+ en ligne de commande
- Android **SDK 34** (Compile SDK)
- Android **8.0 minimum** (API 26) sur l'appareil cible

### Via Android Studio
1. Cloner le repo : `git clone https://github.com/VOTRE_NOM/VOTRE_REPO.git`
2. Ouvrir le dossier dans **Android Studio**
3. Attendre la synchronisation Gradle
4. **Build > Build APK(s)** ou cliquer sur ▶️

### Via ligne de commande
```bash
git clone https://github.com/VOTRE_NOM/VOTRE_REPO.git
cd VOTRE_REPO
./gradlew assembleDebug
# APK généré dans : app/build/outputs/apk/debug/app-debug.apk
```

---

## ⚙️ Configuration

### Activer le Service d'Accessibilité
Après installation, l'app vous guidera automatiquement :
1. Appuyez sur **"Démarrer le service d'accessibilité"**
2. Allez dans **Paramètres > Accessibilité > Veracity Analyzer**
3. Activez le service et accordez les permissions

### Rapports générés
Les rapports Markdown sont sauvegardés dans :
```
Android/data/com.veracity.analyzer/files/VeracityReports/
```
- `session_01_2026-08-13_15-30-00.md` — rapport de session numéroté
- `latest.md` — toujours le dernier rapport généré

---

## 🛠️ Stack Technique

| Composant | Technologie |
|-----------|-------------|
| Langage | Kotlin 100% |
| Architecture | MVVM (ViewModel + StateFlow) |
| Service | `AccessibilityService` Android |
| Async | Kotlin Coroutines |
| UI | XML Layouts + ViewBinding |
| Min SDK | API 26 (Android 8.0) |
| Compile SDK | API 34 (Android 14) |

---

## 🔒 Permissions Requises

| Permission | Raison |
|------------|--------|
| `BIND_ACCESSIBILITY_SERVICE` | Nécessaire pour écouter les interactions tactiles système |
| Stockage interne (`getExternalFilesDir`) | Pour sauvegarder les rapports Markdown sans permission dangereuse |

> ⚠️ **Note de confidentialité** : Cette application analyse uniquement les *métadonnées* des interactions (timings, coordonnées) et ne capture **aucun contenu** (textes saisis, captures d'écran, données personnelles).

---

## 📄 Licence

Ce projet est open-source. Libre à vous de le modifier et de l'adapter à vos besoins.
