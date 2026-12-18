-- MediGest : base de données MySQL (XAMPP)
-- phpMyAdmin > onglet "Importer" > choisir ce fichier > Exécuter
CREATE DATABASE IF NOT EXISTS medigest CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE medigest;

DROP TABLE IF EXISTS rendez_vous;
DROP TABLE IF EXISTS patient;

CREATE TABLE patient (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(80) NOT NULL,
  prenom VARCHAR(80) NOT NULL,
  date_naissance DATE NULL,
  sexe VARCHAR(10) NULL,
  telephone VARCHAR(20) NULL,
  email VARCHAR(120) NULL,
  adresse VARCHAR(200) NULL,
  cin VARCHAR(20) UNIQUE
) ENGINE=InnoDB;

CREATE TABLE rendez_vous (
  id INT AUTO_INCREMENT PRIMARY KEY,
  patient_id INT NOT NULL,
  date_rdv DATE NOT NULL,
  heure TIME NOT NULL,
  statut ENUM('CONFIRME','EN_ATTENTE','ANNULE','TERMINE') NOT NULL DEFAULT 'EN_ATTENTE',
  motif TEXT NULL,
  CONSTRAINT fk_rdv_patient FOREIGN KEY (patient_id) REFERENCES patient(id) ON DELETE CASCADE,
  INDEX idx_creneau (date_rdv, heure)
) ENGINE=InnoDB;

INSERT INTO patient (nom, prenom, date_naissance, sexe, telephone, email, adresse, cin) VALUES
('El Amrani','Sara','1995-03-14','Féminin','06 12 34 56 78','sara@email.com','Marrakech','AB123456'),
('Alaoui','Youssef','1990-07-02','Masculin','06 23 45 67 89','youssef@email.com','Agadir','CD234567'),
('Tazi','Khadija','1988-11-21','Féminin','06 34 56 78 90','khadija@email.com','Casablanca','EF345678'),
('Berrada','Omar','1979-01-09','Masculin','06 45 67 89 01','omar@email.com','Rabat','GH456789'),
('Lahlou','Imane','2001-05-30','Féminin','06 56 78 90 12','imane@email.com','Agadir','IJ567890');

INSERT INTO rendez_vous (patient_id, date_rdv, heure, statut, motif) VALUES
(4,'2026-12-08','10:30','TERMINE','Suivi'),
(5,'2026-12-09','11:00','TERMINE','Consultation cardio'),
(1,'2026-12-10','09:00','CONFIRME','Contrôle annuel'),
(2,'2026-12-10','10:30','EN_ATTENTE','Palpitations'),
(3,'2026-12-11','14:00','CONFIRME','Fatigue'),
(4,'2026-12-12','11:15','ANNULE','Contrôle pédiatrique'),
(5,'2026-12-12','16:00','CONFIRME','Bilan'),
(1,'2026-12-14','09:00','EN_ATTENTE','Renouvellement ordonnance'),
(5,'2026-12-16','10:00','CONFIRME','Résultats analyses'),
(2,'2026-12-17','15:00','CONFIRME','Toux persistante'),
(3,'2026-12-18','10:00','CONFIRME','Contrôle tension'),
(4,'2026-12-22','10:00','EN_ATTENTE','Certificat médical');
