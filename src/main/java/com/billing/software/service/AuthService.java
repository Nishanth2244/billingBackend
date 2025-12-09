package com.billing.software.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.billing.software.dto.ChangePasswordRequest;
import com.billing.software.dto.ForgotPasswordRequest;
import com.billing.software.dto.ResetPasswordWithOtpRequest;
import com.billing.software.entity.PasswordResetOTP;
import com.billing.software.entity.User;
import com.billing.software.repository.PasswordRepository;
import com.billing.software.repository.UserRepository;

@Service
public class AuthService {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private PasswordRepository otpRepository;

	@Autowired
	private JavaMailSender mailSender;


	// CHANGE PASSWORD (logged-in user)
	public String changePassword(ChangePasswordRequest changePasswordRequest, String email) {

		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("User not found"));

		if (!passwordEncoder.matches(changePasswordRequest.getOldPassword(), user.getPassword())) {
			throw new RuntimeException("Old password didn’t match");
		}

		if (!changePasswordRequest.getNewPassword().equals(changePasswordRequest.getConfirmNewPassword())) {
			throw new RuntimeException("New password & Confirm password mismatch");
		}

		if (passwordEncoder.matches(changePasswordRequest.getConfirmNewPassword(), user.getPassword())) {
			throw new RuntimeException("New password cannot be the same as old password");
		}

		user.setPassword(passwordEncoder.encode(changePasswordRequest.getConfirmNewPassword()));
		userRepository.save(user);

		return "Password Updated Successfully";
	}


	private String generateOtp() {
		return String.valueOf((int) (Math.random() * 900000) + 100000);
	}


	// FORGOT PASSWORD → SEND OTP
	@Transactional
	public String sendOtp(ForgotPasswordRequest request) {

		// find user using email
		User user = userRepository.findByEmail(request.getEmail())
				.orElseThrow(() -> new RuntimeException("User Not Found"));

		if (user.getEmail() == null || user.getEmail().isEmpty()) {
			throw new RuntimeException("User email missing");
		}

		String otp = generateOtp();

		// delete old OTP
		otpRepository.deleteByEmail(user.getEmail());

		// save new OTP
		otpRepository.save(
				PasswordResetOTP.builder()
						.email(user.getEmail())
						.otp(otp)
						.expiryTime(LocalDateTime.now().plusMinutes(10))
						.build()
		);

		// send mail
		sendEmail(user.getEmail(), otp, user.getName());

		return "OTP sent successfully";
	}


	private void sendEmail(String email, String otp, String username) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(email);
		msg.setSubject("Password Reset OTP - " + username);
		msg.setText("Your OTP for password reset is: " + otp +
				"\n\nThis OTP expires in 10 minutes.");

		mailSender.send(msg);
	}



	// RESET PASSWORD USING OTP
	@Transactional
	public String resetPassword(ResetPasswordWithOtpRequest request) {

		PasswordResetOTP otpData = otpRepository.findByEmail(request.getEmail())
				.orElseThrow(() -> new RuntimeException("Please request OTP again"));

		if (otpData.getExpiryTime().isBefore(LocalDateTime.now())) {
			otpRepository.deleteByEmail(request.getEmail());
			throw new RuntimeException("OTP expired");
		}

		if (!otpData.getOtp().equals(request.getOtp())) {
			throw new RuntimeException("Invalid OTP");
		}

		if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
			throw new RuntimeException("Passwords do not match");
		}

		User user = userRepository.findByEmail(request.getEmail())
				.orElseThrow(() -> new RuntimeException("User not found"));

		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		userRepository.save(user);

		otpRepository.deleteByEmail(request.getEmail());

		return "Password reset successfully";
	}
	
	public void sendCredentials(String email, String username, String password) {

	    SimpleMailMessage msg = new SimpleMailMessage();
	    msg.setTo(email);
	    msg.setSubject("Your Login Credentials");

	    String body = "Hello " + username + ",\n\n"
	            + "Your login credentials are:\n"
	            + "Email: " + email + "\n"
	            + "Password: " + password + "\n\n"
	            + "Please keep your credentials safe.\n"
	            + "Thank you!";

	    msg.setText(body);

	    mailSender.send(msg);
	}


}
