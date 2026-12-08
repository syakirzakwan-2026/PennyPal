package pennypal.model;

/** A registered student user. Extends the abstract User parent. */
public class Student extends User {

    private String username;
    private String university;
    private String city;
    private String residentialArea;
    private String homeCurrency;
    private String preferredLanguage;

    public Student(String userId, String fullName, String email, String passwordHash,
                   String username, String university, String city, String residentialArea,
                   String homeCurrency, String preferredLanguage) {
        super(userId, fullName, email, passwordHash);
        this.username = username;
        this.university = university;
        this.city = city;
        this.residentialArea = residentialArea;
        this.homeCurrency = homeCurrency;
        this.preferredLanguage = preferredLanguage;
    }

    @Override
    public String getRoleName() {
        return "Student";
    }

    @Override
    public String getRoleTag() {
        return "STUDENT";
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUniversity() {
        return university;
    }

    public String getCity() {
        return city;
    }

    public String getResidentialArea() {
        return residentialArea;
    }

    public String getHomeCurrency() {
        return homeCurrency;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public void setUniversity(String university) {
        this.university = university;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public void setResidentialArea(String residentialArea) {
        this.residentialArea = residentialArea;
    }

    public void setHomeCurrency(String homeCurrency) {
        this.homeCurrency = homeCurrency;
    }

    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }
}
