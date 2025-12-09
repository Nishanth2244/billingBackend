package com.billing.software.controller;
 
import java.util.List;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
 
import com.billing.software.entity.User;
import com.billing.software.service.UserService;
 
import lombok.extern.slf4j.Slf4j;
 
@Slf4j
@RestController
@RequestMapping("/api/user")
public class UserController {
	
	@Autowired
	private UserService userService;

	@GetMapping("/allCashiers")
	public List<User> getAllCashiers(){
		log.info("getting all the CASHIERS");
		return userService.getCashiers();
	}
	
	@PutMapping("/statusUpdate/{id}")
	public User statusUpdate(@RequestParam Boolean status, @PathVariable Long id ) {
		
		log.info("REQUEST to change STATUS");
		return userService.status(status, id);
	}
}