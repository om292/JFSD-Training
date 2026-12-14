package com.ridehailing.service;

import com.ridehailing.model.user.Customer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CustomerService {

    private final List<Customer> customers = new ArrayList<>();

    public void registerCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }
        if (customers.contains(customer)) {
            throw new IllegalArgumentException("Customer already registered");
        }
        customers.add(customer);
    }

    public Customer findById(String id) {
        for (Customer customer : customers) {
            if (customer.getId().equals(id)) {
                return customer;
            }
        }
        return null;
    }

    public List<Customer> getAllCustomers() {
        return Collections.unmodifiableList(customers);
    }

    public int getTotalCustomers() {
        return customers.size();
    }
}
