package clinic.model;

public interface ILoginable {
    boolean login(String username, String password);
    void logout();
    boolean isLoggedIn();
}
