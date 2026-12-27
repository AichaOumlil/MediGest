package medigest.patients;

public class Utilisateur {
    private final int id;
    private final String identifiant;
    private final RoleUtilisateur role;

    public Utilisateur(int id, String identifiant, RoleUtilisateur role) {
        this.id = id; this.identifiant = identifiant; this.role = role;
    }
    public int getId() { return id; }
    public String getIdentifiant() { return identifiant; }
    public RoleUtilisateur getRole() { return role; }
}
