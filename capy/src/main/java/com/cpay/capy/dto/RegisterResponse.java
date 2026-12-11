
package com.cpay.capy.dto;

public class RegisterResponse {

    private boolean success;
    private String message;
    private Long registrationId;

    public RegisterResponse() {
    }

    public RegisterResponse(boolean success, String message,
                            Long registrationId) {
        this.success = success;
        this.message = message;
        this.registrationId = registrationId;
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

    public Long getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(Long registrationId) {
        this.registrationId = registrationId;
    }
}
