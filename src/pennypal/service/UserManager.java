package pennypal.service;

import pennypal.exception.DuplicateUserException;
import pennypal.model.Admin;
import pennypal.model.Student;
import pennypal.model.User;

/**
 * Stores all registered users in a plain array with a separate counter.
 * Provides registration, login and lookup. No Java Collections are used.
 */
public class UserManager {

    private User[] users = new User[200];
    private int userCount = 0;

    private int nextUserNumber = 1;

    public User[] getUsersArray() {
        return users;
    }

    public int getUserCount() {
        return userCount;
    }

    /** Used by FileManager when loading saved users. */
    public void addUserDirect(User user) {
        if (userCount >= users.length) {
            throw new IllegalStateException("User storage is full.");
        }
        users[userCount] = user;
        userCount++;
    }

    public void setNextUserNumber(int number) {
        this.nextUserNumber = number;
    }

    public int getNextUserNumber() {
        return nextUserNumber;
    }

    public String generateUserId() {
        String id = String.format("U%03d", nextUserNumber);
        nextUserNumber++;
        return id;
    }

    public Student registerStudent(String fullName, String username, String email, String password,
                                String university, String city, String residentialArea,
                                String homeCurrency, String preferredLanguage)
            throws DuplicateUserException {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new DuplicateUserException("Full name cannot be empty.");
        }
        if (username == null || !username.matches("[A-Za-z0-9_]{3,20}")) {
            throw new DuplicateUserException("Username must be 3-20 characters (letters, numbers, underscore).");
        }
        if (findStudentByUsername(username) != null) {
            throw new DuplicateUserException("That username is already taken.");
        }
        if (email == null || !email.contains("@") || !email.contains(".")) {
            throw new DuplicateUserException("Please enter a valid email address.");
        }
        if (password == null || password.length() < 4) {
            throw new DuplicateUserException("Password must be at least 4 characters.");
        }
        if (findUserByEmail(email) != null) {
            throw new DuplicateUserException("An account with this email already exists.");
        }
        String userId = generateUserId();
        Student student = new Student(userId, fullName.trim(), email.trim().toLowerCase(),
                hashPassword(password), username.trim(), university, city, residentialArea, homeCurrency, preferredLanguage);
        addUserDirect(student);
        return student;
    }

    /** Logs in by email + password. Returns the User or null when rejected. */
    public User login(String email, String password) {
        User user = findUserByEmail(email);
        if (user == null) {
            return null;
        }
        if (user.getPasswordHash().equals(hashPassword(password))) {
            return user;
        }
        return null;
    }

    public User findUserById(String userId) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUserId().equals(userId)) {
                return users[i];
            }
        }
        return null;
    }

    public Student findStudentByUsername(String username) {
        if (username == null) {
            return null;
        }
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof Student
                    && ((Student) users[i]).getUsername() != null
                    && ((Student) users[i]).getUsername().equalsIgnoreCase(username.trim())) {
                return (Student) users[i];
            }
        }
        return null;
    }

    /** Deletes a user account. Returns false when the ID is unknown. */
    public boolean deleteUser(String userId) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUserId().equals(userId)) {
                for (int j = i; j < userCount - 1; j++) {
                    users[j] = users[j + 1];
                }
                users[userCount - 1] = null;
                userCount--;
                return true;
            }
        }
        return false;
    }

    public User findUserByEmail(String email) {
        if (email == null) {
            return null;
        }
        String cleaned = email.trim().toLowerCase();
        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equals(cleaned)) {
                return users[i];
            }
        }
        return null;
    }

    /** Demo-only hash so no plaintext password is stored in the text files. */
    public static String hashPassword(String password) {
        // must never contain '|' (the file delimiter) or the saved record breaks
        return "H" + Integer.toHexString(password.hashCode());
    }

    /** Small helper used by the demo-data seed to add an admin account directly. */
    public Admin createAdmin(String fullName, String email, String password, String adminLevel)
            throws DuplicateUserException {
        if (findUserByEmail(email) != null) {
            throw new DuplicateUserException("An account with this email already exists.");
        }
        Admin admin = new Admin(generateUserId(), fullName, email, hashPassword(password), adminLevel);
        addUserDirect(admin);
        return admin;
    }
}
