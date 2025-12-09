package com.billing.software.repository;
 
import com.billing.software.entity.BillingRequest;
import org.springframework.data.jpa.repository.JpaRepository;
 
public interface BillingRequestRepository extends JpaRepository<BillingRequest, Long> {
}