/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Controller;

import Model.User;
import java.util.Arrays;

/**
 *
 * @author dave
 */
public class AuthController {
    public static class LoginResult {
        public final User user;
        public final String lastAttempt;
        public final String lastStatus;
        
        LoginResult(User user, String lastAttempt, String lastStatus) {
            this.user = user;
            this.lastAttempt = lastAttempt;
            this.lastStatus = lastStatus;
        }
    }
    
    private final Main main;
    
    public AuthController(Main main) {
        this.main = main;
    }
    
    public LoginResult login(String username, char[] password) {
        try {
            if (!Validator.isValidUsername(username) || password.length == 0 || password.length > Validator.PASSWORD_MAX) {
                main.log("VALIDATION_FAILURE", "unknown", "Login input rejected");
                return null;
            }
            
            User user = main.sqlite.getUser(username);
            
            if (user == null) {
                main.log("LOGIN_FAILED", username, "Unknown user");
                return null;
            }
            
            if (user.getRole() == 1 || user.getLocked() == 1) {
                main.log("LOGIN_FAILED", username, "Attempt on disabled account");
                return null;
            }
            
            String now = new java.sql.Timestamp(System.currentTimeMillis()).toString();
            
            if (!PasswordUtil.verify(password, user.getPassword())) {
                boolean disabled = main.sqlite.recordFailure(username, now);
                main.log("LOGIN_FAILED", username, "Wrong password");
                
                if (disabled) {
                    main.log("ACCOUNT_LOCKED", username, "Disabled after 5 failed attempts");
                }
                
                return null;
            }
            
            String[] last = main.sqlite.getLastAttempt(username);
            main.sqlite.recordSuccess(username, now);
            main.log("LOGIN_SUCCESS", username, "Successful login");
            return new LoginResult(user, last[0], last[1]);
        } catch (Exception e) {
            return null;
        }
    }
    
    public boolean register(String username, char[] password, char[] confirm) {
        try {
            if (!Validator.isValidUsername(username) || !Validator.isValidPassword(password) || !Arrays.equals(password, confirm) || main.sqlite.getUser(username) != null) {
                main.log("VALIDATION_FAILURE", "unknown", "Registration rejected");
                return false;
            }
            main.sqlite.addUser(username, PasswordUtil.hash(password));
            main.log("NOTICE", username, "User registered");
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    public boolean changePassword(String username, char[] currentPass, char[] newPass, char[] confirmNewPass) {
        try {
            User user = main.sqlite.getUser(username);
            
            if (user == null) {
                main.log("PASSWORD CHANGE FAILED", username, "Username doesn't exist");
                return false;
            }
            
            if (!PasswordUtil.verify(currentPass, user.getPassword())) {
                main.log("PASSWORD CHANGE FAILED", username, "Current password doesn't match");
                return false;
            }
            
            if (!Validator.isValidPassword(newPass)) {
                main.log("PASSWORD CHANGE FAILED", username, "Invalid New Password");
                return false;
            }
            
            if (!Arrays.equals(newPass, confirmNewPass)) {
                main.log("PASSWORD CHANGE FAILED", username, "Passwords do not match");
                return false;
            }
            
            if (Arrays.equals(currentPass, newPass)) {
                main.log("PASSWORD CHANGE FAILED", username, "Current and New Password is the same");
                return false;
            }
            
            boolean ok = main.sqlite.updatePassword(username, PasswordUtil.hash(newPass));
            main.log(ok ? "PASSWORD_CHANGED" : "PASSWORD_CHANGE_FAILED", username, ok ? "Password changed" : "Update failed");
            return ok;
        } catch (Exception e) {
            return false;
        }
    }
}
