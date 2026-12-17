# MediGest – Espace Rendez-vous (JavaFX + MySQL)

## 1. Base de données (XAMPP)
1. Lancer XAMPP > Start **MySQL** (Apache aussi pour phpMyAdmin).
2. Ouvrir http://localhost/phpmyadmin > onglet **Importer** > choisir `sql/database.sql` > Exécuter.
   (Si mot de passe root MySQL non vide : modifier `Database.java`.)

## 2. Eclipse
1. File > Import > **Existing Maven Projects** > choisir le dossier MediGest.
2. Attendre le téléchargement des dépendances (JavaFX + MySQL connector).
3. Clic droit sur `medigest/Launcher.java` > Run As > **Java Application**.

## 3. Scene Builder
Clic droit sur un `.fxml` (src/main/resources/view) > Open with SceneBuilder.
