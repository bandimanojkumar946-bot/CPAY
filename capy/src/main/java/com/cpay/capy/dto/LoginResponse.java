
package com.cpay.capy.dto;

import java.math.BigDecimal;

public class LoginResponse {

    private boolean success;
    private String message;
    private String accessToken;
    private UserData user;

    public LoginResponse() {
    }

    public LoginResponse(boolean success, String message,
                         String accessToken, UserData user) {
        this.success = success;
        this.message = message;
        this.accessToken = accessToken;
        this.user = user;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public UserData getUser() {
        return user;
    }

    public void setUser(UserData user) {
        this.user = user;
    }

    public static class UserData {

        private Long id;
        private String name;
        private String mobile;
        private String email;
        private BigDecimal balance;

        public UserData() {
        }

        public UserData(Long id, String name, String mobile,
                        String email, BigDecimal balance) {
            this.id = id;
            this.name = name;
            this.mobile = mobile;
            this.email = email;
            this.balance = balance;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getMobile() {
            return mobile;
        }

        public void setMobile(String mobile) {
            this.mobile = mobile;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public BigDecimal getBalance() {
            return balance;
        }

        public void setBalance(BigDecimal balance) {
            this.balance = balance;
        }
    }
}
