package com.billing.software.service;
 
import java.util.List;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
 
import com.billing.software.entity.Role;
import com.billing.software.entity.User;
import com.billing.software.repository.UserRepository;
 
@Service
public class UserService {
	@Autowired
	private UserRepository userRepository;
 
	public List<User> getCashiers() {
		return userRepository.findAllByRolesContaining(Role.ROLE_CASHIER) ;
	}
 
}