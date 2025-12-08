package com.billing.software.dto;

import lombok.Data;

@Data
public class ResetPasswordWithOtpRequest {
    private String email;
    private String otp;
    private String newPassword;
    private String confirmNewPassword;
}