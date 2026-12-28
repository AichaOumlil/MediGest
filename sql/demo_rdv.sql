-- Données de démonstration (après medecins_module.sql) : à importer le jour de la soutenance (une seule fois)
USE medigest;
INSERT INTO rendez_vous (patient_id, date_rdv, heure, statut, motif, medecin_id) VALUES
(1, CURDATE(), '17:00', 'CONFIRME', 'Contrôle', 1),
(2, CURDATE() + INTERVAL 1 DAY, '09:00', 'EN_ATTENTE', 'Consultation', 2),
(3, CURDATE() + INTERVAL 2 DAY, '10:30', 'CONFIRME', 'Suivi', 1),
(4, CURDATE() + INTERVAL 3 DAY, '11:00', 'EN_ATTENTE', 'Bilan', 2);
