package com.billing.software.service;
 
import java.util.List;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
 
import com.billing.software.entity.Role;
import com.billing.software.entity.User;
import com.billing.software.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;
 

@Slf4j
@Service
public class UserService {
	@Autowired
	private UserRepository userRepository;
 
	public List<User> getCashiers() {
		return userRepository.findAllByRolesContaining(Role.ROLE_CASHIER) ;
	}

	public User status(Boolean status, Long id) {
		
		User user = userRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("User not found with id "+ id));
		
		user.setIsActive(status);
		userRepository.save(user);
		
		log.info("{} status updated to {} succesfully", user.getName(), status);
		return user;
	}
 
}