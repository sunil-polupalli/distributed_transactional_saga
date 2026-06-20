package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.InventoryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);

    @PostMapping
    public ResponseEntity<String> reserveInventory(@RequestBody InventoryRequest request) {
        log.info("Received inventory reservation request for order: {}", request.getOrderId());
        
        if ("302".equals(request.getOrderId())) {
            log.error("Inventory reservation failed for order: {}", request.getOrderId());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Inventory Reservation Failed");
        }
        
        log.info("Inventory reserved successfully for order: {}", request.getOrderId());
        return ResponseEntity.ok("Inventory Reserved");
    }
}
